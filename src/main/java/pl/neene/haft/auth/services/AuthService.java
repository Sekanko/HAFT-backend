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
import pl.neene.haft.auth.model.NeeNeUser;
import pl.neene.haft.auth.records.*;
import pl.neene.haft.auth.repositories.NeeNeUserRepository;
import pl.neene.haft.common.enums.Visibility;
import pl.neene.haft.common.services.S3Service;

import java.util.UUID;

@Service
@RequiredArgsConstructor
@Slf4j
public class AuthService {
    private final NeeNeUserRepository userRepository;
    private final PasswordEncoder passwordEncoder;
    private final JwtService jwtService;
    private final RefreshTokenService refreshTokenService;
    private final S3Service s3Service;

    public RegisterUserResponse register(@Valid RegisterUserRequest request) {
        String email = request.email();
        validateEmail(email);

        NeeNeUser user = new NeeNeUser();
        user.setEmail(email);
        user.setFirstName(request.firstName());
        user.setLastName(request.lastName());
        user.setPasswordHash(passwordEncoder.encode(request.password()));
        user.setVisibility(Visibility.PUBLIC);
        userRepository.save(user);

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
    public UpdateProfileResponse updateUserProfile(UUID userId, @Valid UpdateProfileRequest request, byte[] profilePicture) {
        NeeNeUser user = userRepository.findById(userId).orElseThrow(() -> {
            log.warn("User with id {} not found", userId);
            return new UserDoesNotExist(userId.toString());
        });

        if (!passwordEncoder.matches(request.password(), user.getPasswordHash())){
            log.warn("User {} tried to update profile but password was incorrect", userId);
            throw new IncorrectPasswordException();
        }

        String email = request.email();
        String firstName = request.firstName();
        String lastName = request.lastName();
        Visibility visibility = request.visibility();

        if (email != null && !email.equals(user.getEmail()) && validateEmail(email)) {
            user.setEmail(email);
        }
        if (firstName != null && !firstName.isBlank()) user.setFirstName(firstName.trim());
        if (lastName != null && !lastName.isBlank()) user.setLastName(lastName.trim());
        if (visibility != null) user.setVisibility(visibility);

        if (profilePicture != null){
            String oldKey = user.getAvatarKey();
            String newKey = "profile/" + UUID.randomUUID() + ".png";

            s3Service.storeWithRollback(profilePicture, newKey, true);
            s3Service.deleteAfterCommit(oldKey, true);

            user.setAvatarKey(newKey);
        }

        userRepository.save(user);

        return new UpdateProfileResponse(userId);
    }

    private boolean validateEmail(String email){
        if (userRepository.existsByEmail(email)) {
            log.warn("User with email {} already exists!", email);
            throw new UserAlreadyExistsException();
        }
        return true;
    }
}
