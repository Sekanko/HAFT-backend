package pl.neene.haft.auth.services;

import jakarta.transaction.Transactional;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;
import pl.neene.haft.auth.exceptions.UserDoesNotExist;
import pl.neene.haft.auth.model.NeeNeUser;
import pl.neene.haft.auth.model.UserActionTokenPurpose;
import pl.neene.haft.auth.records.MessageResponse;
import pl.neene.haft.auth.repositories.NeeNeUserRepository;
import pl.neene.haft.common.exceptions.BadRequestException;
import pl.neene.haft.common.exceptions.ConflictException;
import pl.neene.haft.common.services.MailService;

import java.time.Duration;
import java.time.Instant;
import java.util.UUID;

@Slf4j
@Service
public class EmailVerificationService {
    private static final Duration RESEND_COOLDOWN = Duration.ofMinutes(1);

    private final UserActionTokenService tokenService;
    private final NeeNeUserRepository userRepository;
    private final MailService mailService;
    private final AccountMailFactory mailFactory;
    private final Duration validity;

    public EmailVerificationService(
            UserActionTokenService tokenService,
            NeeNeUserRepository userRepository,
            MailService mailService,
            AccountMailFactory mailFactory,
            @Value("${app.email-verification-validity}") Duration validity
    ) {
        this.tokenService = tokenService;
        this.userRepository = userRepository;
        this.mailService = mailService;
        this.mailFactory = mailFactory;
        this.validity = validity;
    }

    @Transactional
    public void sendVerification(NeeNeUser user) {
        String token = tokenService.issue(user, UserActionTokenPurpose.EMAIL_VERIFICATION, validity);
        mailService.send(mailFactory.emailVerification(user, token, validity));
        log.info("Email verification sent to user {}", user.getId());
    }

    @Transactional
    public MessageResponse verify(String rawToken) {
        NeeNeUser user = tokenService.consume(rawToken, UserActionTokenPurpose.EMAIL_VERIFICATION);
        if (user.getEmailVerifiedAt() == null) {
            user.setEmailVerifiedAt(Instant.now());
            log.info("User {} verified email", user.getId());
        }
        return new MessageResponse("Email verified successfully");
    }

    @Transactional
    public MessageResponse resend(UUID userId) {
        NeeNeUser user = userRepository.findById(userId)
                .orElseThrow(() -> new UserDoesNotExist("User not found"));

        if (user.getEmailVerifiedAt() != null) throw new ConflictException("Email is already verified");
        if (tokenService.wasIssuedRecently(userId, UserActionTokenPurpose.EMAIL_VERIFICATION, RESEND_COOLDOWN)) {
            throw new BadRequestException("Wait a minute before requesting another email");
        }

        sendVerification(user);
        return new MessageResponse("Verification email sent");
    }
}
