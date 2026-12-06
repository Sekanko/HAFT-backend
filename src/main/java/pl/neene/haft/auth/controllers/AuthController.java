package pl.neene.haft.auth.controllers;

import io.swagger.v3.oas.annotations.Operation;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseCookie;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.*;
import pl.neene.haft.auth.records.*;
import pl.neene.haft.auth.services.AuthService;
import pl.neene.haft.auth.services.EmailVerificationService;
import pl.neene.haft.auth.services.PasswordResetService;

import java.util.UUID;

@RestController
@RequestMapping("/api/auth")
@RequiredArgsConstructor
public class AuthController {
    private final static String REFRESH_TOKEN_COOKIE_NAME = "refresh_token";

    private final AuthService authService;
    private final PasswordResetService passwordResetService;
    private final EmailVerificationService emailVerificationService;

    @PostMapping("/register")
    public ResponseEntity<RegisterUserResponse> registerUser(@Valid @RequestBody RegisterUserRequest request){
        RegisterUserResponse response = authService.register(request);
        return ResponseEntity.status(HttpStatus.CREATED).body(response);
    }

    @PostMapping("/login")
    public ResponseEntity<LoginUserResponse> loginUserWithCredentials(@Valid @RequestBody LoginUserRequest request){
        AuthResult result = authService.loginUser(request);
        ResponseCookie cookie = createRefreshTokenCookieFromAuthResult(result);
        LoginUserResponse response = new LoginUserResponse(result.accessToken());

        return ResponseEntity
                .status(HttpStatus.OK)
                .header(HttpHeaders.SET_COOKIE, cookie.toString())
                .body(response);
    }

    @PostMapping("/refresh")
    public ResponseEntity<RefreshResponse> refreshTokens(@CookieValue(name = REFRESH_TOKEN_COOKIE_NAME) String refreshToken){
        AuthResult result = authService.refreshToken(refreshToken);
        ResponseCookie cookie = createRefreshTokenCookieFromAuthResult(result);
        RefreshResponse response = new RefreshResponse(result.accessToken());

        return ResponseEntity
                .status(HttpStatus.OK)
                .header(HttpHeaders.SET_COOKIE, cookie.toString())
                .body(response);
    }

    private ResponseCookie createRefreshTokenCookieFromAuthResult(AuthResult result){
        return ResponseCookie.from(REFRESH_TOKEN_COOKIE_NAME)
                .httpOnly(true)
                .secure(true)
                .sameSite("Strict")
                .path("/")
                .maxAge(result.expiresIn())
                .value(result.refreshToken())
                .build();
    }

    @PostMapping("/logout")
    public ResponseEntity<Void> logout(@CookieValue(name = REFRESH_TOKEN_COOKIE_NAME) String refreshToken){
        authService.logout(refreshToken);

        ResponseCookie deleteCookie = ResponseCookie.from(REFRESH_TOKEN_COOKIE_NAME, "")
                .httpOnly(true)
                .secure(true)
                .sameSite("Strict")
                .path("/")
                .maxAge(0)
                .build();

        return ResponseEntity
                .status(HttpStatus.NO_CONTENT)
                .header(HttpHeaders.SET_COOKIE, deleteCookie.toString())
                .build();
    }

    @PatchMapping("/edit")
    public ResponseEntity<UpdateProfileResponse> updateProfile(
            @Valid @RequestBody UpdateProfileRequest request,
            @AuthenticationPrincipal UUID userId
    ){
        UpdateProfileResponse result = authService.updateUserProfile(userId, request);
        return ResponseEntity.status(HttpStatus.OK).body(result);
    }

    @PostMapping("/password-reset/request")
    @Operation(
            summary = "Send a password reset link",
            description = """
                    Always returns 202, whether the email belongs to an account or not.
                    The email contains a link `{frontend}/reset-password?token=...`.
                    """
    )
    public ResponseEntity<MessageResponse> requestPasswordReset(@Valid @RequestBody PasswordResetRequest request){
        return ResponseEntity.status(HttpStatus.ACCEPTED).body(passwordResetService.requestReset(request.email()));
    }

    @PostMapping("/password-reset/validate")
    @Operation(
            summary = "Check a password reset token before showing the form",
            description = "Returns the masked email of the account and when the token expires, or 400 if the link is invalid."
    )
    public ResponseEntity<PasswordResetTokenInfo> validatePasswordResetToken(@Valid @RequestBody ActionTokenRequest request){
        return ResponseEntity.ok(passwordResetService.validate(request.token()));
    }

    @PostMapping("/password-reset/confirm")
    @Operation(
            summary = "Set a new password using the token from the email",
            description = "The token works once. All sessions of the user are logged out."
    )
    public ResponseEntity<MessageResponse> confirmPasswordReset(@Valid @RequestBody PasswordResetConfirmRequest request){
        return ResponseEntity.ok(passwordResetService.confirmReset(request.token(), request.newPassword()));
    }

    @PostMapping("/email/verify")
    @Operation(summary = "Confirm the email using the token from the link `{frontend}/verify-email?token=...`")
    public ResponseEntity<MessageResponse> verifyEmail(@Valid @RequestBody ActionTokenRequest request){
        return ResponseEntity.ok(emailVerificationService.verify(request.token()));
    }

    @PostMapping("/email/resend")
    @Operation(summary = "Send the verification email again (at most once a minute)")
    public ResponseEntity<MessageResponse> resendVerificationEmail(@AuthenticationPrincipal UUID userId){
        return ResponseEntity.status(HttpStatus.ACCEPTED).body(emailVerificationService.resend(userId));
    }
}
