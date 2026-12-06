package pl.neene.haft.auth.services;

import jakarta.transaction.Transactional;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import pl.neene.haft.auth.model.NeeNeUser;
import pl.neene.haft.auth.model.UserActionToken;
import pl.neene.haft.auth.model.UserActionTokenPurpose;
import pl.neene.haft.auth.records.MessageResponse;
import pl.neene.haft.auth.records.PasswordResetTokenInfo;
import pl.neene.haft.auth.repositories.NeeNeUserRepository;
import pl.neene.haft.auth.repositories.RefreshTokenRepository;
import pl.neene.haft.common.services.MailService;

import java.time.Duration;
import java.time.Instant;

@Slf4j
@Service
public class PasswordResetService {
    private static final Duration REQUEST_COOLDOWN = Duration.ofMinutes(1);
    private static final MessageResponse REQUEST_ACCEPTED =
            new MessageResponse("If an account with this email exists, we have sent a password reset link");

    private final UserActionTokenService tokenService;
    private final NeeNeUserRepository userRepository;
    private final RefreshTokenRepository refreshTokenRepository;
    private final PasswordEncoder passwordEncoder;
    private final MailService mailService;
    private final AccountMailFactory mailFactory;
    private final Duration validity;

    public PasswordResetService(
            UserActionTokenService tokenService,
            NeeNeUserRepository userRepository,
            RefreshTokenRepository refreshTokenRepository,
            PasswordEncoder passwordEncoder,
            MailService mailService,
            AccountMailFactory mailFactory,
            @Value("${app.password-reset-validity}") Duration validity
    ) {
        this.tokenService = tokenService;
        this.userRepository = userRepository;
        this.refreshTokenRepository = refreshTokenRepository;
        this.passwordEncoder = passwordEncoder;
        this.mailService = mailService;
        this.mailFactory = mailFactory;
        this.validity = validity;
    }

    @Transactional
    public MessageResponse requestReset(String email) {
        userRepository.findByEmail(email)
                .filter(user -> user.getDeletedAt() == null)
                .ifPresentOrElse(this::sendResetLink,
                        () -> log.info("Password reset requested for unknown email"));
        return REQUEST_ACCEPTED;
    }

    @Transactional
    public PasswordResetTokenInfo validate(String rawToken) {
        UserActionToken token = tokenService.getValid(rawToken, UserActionTokenPurpose.PASSWORD_RESET);
        return new PasswordResetTokenInfo(maskEmail(token.getUser().getEmail()), token.getExpiresAt());
    }

    @Transactional
    public MessageResponse confirmReset(String rawToken, String newPassword) {
        NeeNeUser user = tokenService.consume(rawToken, UserActionTokenPurpose.PASSWORD_RESET);

        user.setPasswordHash(passwordEncoder.encode(newPassword));
        if (user.getEmailVerifiedAt() == null) user.setEmailVerifiedAt(Instant.now());
        refreshTokenRepository.setRevokedByUser(user);

        mailService.send(mailFactory.passwordChanged(user));
        log.info("User {} reset password", user.getId());
        return new MessageResponse("Password changed successfully");
    }

    private void sendResetLink(NeeNeUser user) {
        if (tokenService.wasIssuedRecently(user.getId(), UserActionTokenPurpose.PASSWORD_RESET, REQUEST_COOLDOWN)) {
            log.info("Password reset for user {} requested again within cooldown, skipping", user.getId());
            return;
        }
        String token = tokenService.issue(user, UserActionTokenPurpose.PASSWORD_RESET, validity);
        mailService.send(mailFactory.passwordReset(user, token, validity));
        log.info("Password reset link sent to user {}", user.getId());
    }

    private static String maskEmail(String email) {
        int at = email.indexOf('@');
        if (at <= 0) return "***";
        return email.charAt(0) + "***" + email.substring(at);
    }
}
