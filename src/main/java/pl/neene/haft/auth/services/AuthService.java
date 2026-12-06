package pl.neene.haft.auth.services;

import jakarta.transaction.Transactional;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import pl.neene.haft.auth.exceptions.IncorrectPasswordException;
import pl.neene.haft.auth.exceptions.UserAlreadyExistsException;
import pl.neene.haft.auth.exceptions.UserDoesNotExist;
import pl.neene.haft.auth.exceptions.UsernameAlreadyTakenException;
import pl.neene.haft.auth.model.NeeNeUser;
import pl.neene.haft.auth.records.*;
import pl.neene.haft.auth.repositories.NeeNeUserRepository;
import pl.neene.haft.common.enums.Visibility;
import pl.neene.haft.media.enums.MediaPurpose;
import pl.neene.haft.media.service.MediaService;

import java.util.UUID;
import java.util.function.Consumer;

@Service
@RequiredArgsConstructor
@Slf4j
public class AuthService {
    private final NeeNeUserRepository userRepository;
    private final PasswordEncoder passwordEncoder;
    private final JwtService jwtService;
    private final RefreshTokenService refreshTokenService;
    private final MediaService mediaService;
    private final EmailVerificationService emailVerificationService;

    @Transactional
    public RegisterUserResponse register(@Valid RegisterUserRequest request) {
        String email = request.email();
        validateEmail(email);
        validateUsername(request.username());

        NeeNeUser user = new NeeNeUser();
        user.setEmail(email);
        user.setUsername(request.username());
        user.setFirstName(request.firstName());
        user.setLastName(request.lastName());
        user.setPasswordHash(passwordEncoder.encode(request.password()));
        user.setVisibility(Visibility.PUBLIC);
        userRepository.save(user);
        emailVerificationService.sendVerification(user);

        log.info("User registered: {}", user);

        return RegisterUserResponse.SUCCESS;
    }

    public AuthResult loginUser(LoginUserRequest request) {
        String email = request.email();

        NeeNeUser user = userRepository.findByEmail(email).orElseThrow(()-> {
            log.warn("Login attempt using email: {}, but user does not exist!", email);
            return new UserDoesNotExist(email);
        });

        if (!passwordEncoder.matches(request.password(), user.getPasswordHash())) {
            log.warn("Login attempt using email: {}, but password is incorrect!", email);
            throw new UserDoesNotExist(email);
        }

        RefreshTokenResult refreshTokenResult = refreshTokenService.generateRefreshToken(user);
        String accessToken = jwtService.generateJWT(user);

        return new AuthResult(refreshTokenResult.refreshToken(), accessToken, refreshTokenResult.expiresIn());
    }

    public AuthResult refreshToken(String rawToken){
        RefreshTokenResult rotationResult = refreshTokenService.refresh(rawToken);
        String accessToken = jwtService.generateJWT(rotationResult.user());
        return new AuthResult(rotationResult.refreshToken(), accessToken, rotationResult.expiresIn());
    }


    public void logout(String refreshToken) {
        refreshTokenService.revokeToken(refreshToken);
    }

    @Transactional
    public UpdateProfileResponse updateUserProfile(UUID userId, @Valid UpdateProfileRequest request) {
        NeeNeUser user = userRepository.findById(userId).orElseThrow(() -> {
            log.warn("User with id {} not found", userId);
            return new UserDoesNotExist(userId.toString());
        });

        if (!passwordEncoder.matches(request.password(), user.getPasswordHash())){
            log.warn("User {} tried to update profile but password was incorrect", userId);
            throw new IncorrectPasswordException();
        }

        String email = request.email();
        boolean emailChanged = email != null && !email.equals(user.getEmail());
        if (emailChanged) {
            validateEmail(email);
            user.setEmail(email);
            user.setEmailVerifiedAt(null);
        }

        String username = request.username();
        if (username != null && !username.equals(user.getUsername())) {
            if (!username.equalsIgnoreCase(user.getUsername())) validateUsername(username);
            user.setUsername(username);
        }

        if (request.newPassword() != null) {
            user.setPasswordHash(passwordEncoder.encode(request.newPassword()));
            log.info("User {} changed password", userId);
        }

        setIfPresent(request.firstName(), user::setFirstName);
        setIfPresent(request.lastName(), user::setLastName);
        setIfPresent(request.visibility(), user::setVisibility);
        setIfPresent(request.showRealName(), user::setShowRealName);

        if (request.avatarMediaId() != null) {
            user.setAvatar(mediaService.replace(userId, user.getAvatar(), request.avatarMediaId(), MediaPurpose.AVATAR));
        }

        if (emailChanged) emailVerificationService.sendVerification(user);

        return new UpdateProfileResponse(userId);
    }

    private static <T> void setIfPresent(T value, Consumer<T> setter) {
        if (value != null) setter.accept(value);
    }

    private void validateEmail(String email){
        if (userRepository.existsByEmail(email)) {
            log.warn("User with email {} already exists!", email);
            throw new UserAlreadyExistsException();
        }
    }

    private void validateUsername(String username){
        if (userRepository.existsByUsernameIgnoreCase(username)) {
            log.warn("Username {} is already taken!", username);
            throw new UsernameAlreadyTakenException();
        }
    }
}
