package com.shipmentplatform.yourapp.service;

import com.shipmentplatform.yourapp.dto.request.CreatePrivilegedUserRequest;
import com.shipmentplatform.yourapp.dto.request.ForgotPasswordRequest;
import com.shipmentplatform.yourapp.dto.request.GoogleLoginRequest;
import com.shipmentplatform.yourapp.dto.request.LoginRequest;
import com.shipmentplatform.yourapp.dto.request.RefreshTokenRequest;
import com.shipmentplatform.yourapp.dto.request.RegisterRequest;
import com.shipmentplatform.yourapp.dto.request.ResendVerificationRequest;
import com.shipmentplatform.yourapp.dto.request.ResetPasswordRequest;
import com.shipmentplatform.yourapp.dto.request.VerifyEmailRequest;
import com.shipmentplatform.yourapp.dto.response.AuthResponse;
import com.shipmentplatform.yourapp.dto.response.MessageResponse;
import com.shipmentplatform.yourapp.dto.response.RegisterResponse;
import com.shipmentplatform.yourapp.dto.response.UserResponse;
import com.shipmentplatform.yourapp.dto.response.UserSummaryResponse;
import com.shipmentplatform.yourapp.event.UserRegisteredEvent;
import com.shipmentplatform.yourapp.exception.BadRequestException;
import com.shipmentplatform.yourapp.exception.ConflictException;
import com.shipmentplatform.yourapp.exception.UnauthorizedException;
import com.shipmentplatform.yourapp.model.Role;
import com.shipmentplatform.yourapp.model.User;
import com.shipmentplatform.yourapp.repository.UserRepository;
import com.shipmentplatform.yourapp.security.JwtService;
import com.shipmentplatform.yourapp.util.SecurityTokenUtil;
import lombok.RequiredArgsConstructor;
import org.springframework.context.ApplicationEventPublisher;
import org.springframework.dao.DuplicateKeyException;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;

import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.time.Duration;
import java.time.Instant;
import java.util.Optional;

@Service
@RequiredArgsConstructor
public class AuthService {

    private static final Duration VERIFICATION_CODE_TTL = Duration.ofMinutes(15);
    private static final Duration PASSWORD_RESET_TTL = Duration.ofMinutes(15);

    private final UserRepository userRepository;
    private final PasswordEncoder passwordEncoder;
    private final ApplicationEventPublisher eventPublisher;
    private final JwtService jwtService;
    private final EmailService emailService;
    private final GoogleTokenVerifierService googleTokenVerifierService;

    public RegisterResponse register(RegisterRequest request) {
        String normalizedEmail = SecurityTokenUtil.normalizeEmail(request.email());
        String normalizedPhone = SecurityTokenUtil.normalizeOptionalText(request.phoneNumber());
        String normalizedCompany = SecurityTokenUtil.normalizeOptionalText(request.companyName());

        Role requestedRole = request.role() != null ? request.role() : Role.CUSTOMER;
        if (requestedRole != Role.CUSTOMER && requestedRole != Role.MERCHANT) {
            throw new BadRequestException("Public registration only allows CUSTOMER or MERCHANT roles");
        }
        if (requestedRole == Role.MERCHANT && normalizedCompany == null) {
            throw new BadRequestException("Company name is required for MERCHANT registration");
        }

        if (userRepository.existsByEmail(normalizedEmail)) {
            throw new ConflictException("Email is already registered");
        }
        if (normalizedPhone != null && userRepository.existsByPhoneNumber(normalizedPhone)) {
            throw new ConflictException("Phone number is already registered");
        }

        String verificationCode = SecurityTokenUtil.generateSixDigitCode();
        User user = User.builder()
                .fullName(request.fullName().trim())
                .email(normalizedEmail)
                .passwordHash(passwordEncoder.encode(request.password()))
                .role(requestedRole)
                .companyName(normalizedCompany)
                .phoneNumber(normalizedPhone)
                .isEmailVerified(false)
                .emailVerificationCodeHash(SecurityTokenUtil.sha256Hex(verificationCode))
                .emailVerificationExpiresAt(Instant.now().plus(VERIFICATION_CODE_TTL))
                .build();

        try {
            User savedUser = userRepository.save(user);

            // Observer Pattern (Publisher): After persisting the user, publish UserRegisteredEvent
            // so UserRegisteredEventListener sends the verification email without coupling AuthService to EmailService.
            eventPublisher.publishEvent(new UserRegisteredEvent(
                    savedUser.getUserId(),
                    savedUser.getEmail(),
                    savedUser.getFullName(),
                    verificationCode
            ));

            return new RegisterResponse(savedUser.getUserId(), savedUser.getEmail(), savedUser.getRole());
        } catch (DuplicateKeyException ex) {
            throw new ConflictException("Email or phone number is already registered");
        }
    }

    public AuthResponse verifyEmail(VerifyEmailRequest request) {
        String normalizedEmail = SecurityTokenUtil.normalizeEmail(request.email());
        User user = userRepository.findByEmail(normalizedEmail)
                .orElseThrow(() -> new BadRequestException("Invalid or expired verification code"));

        if (user.isEmailVerified()) {
            throw new BadRequestException("Email is already verified");
        }
        if (user.getEmailVerificationCodeHash() == null
                || user.getEmailVerificationExpiresAt() == null
                || user.getEmailVerificationExpiresAt().isBefore(Instant.now())) {
            throw new BadRequestException("Invalid or expired verification code");
        }

        String submittedHash = SecurityTokenUtil.sha256Hex(request.code());
        if (!submittedHash.equals(user.getEmailVerificationCodeHash())) {
            throw new BadRequestException("Invalid or expired verification code");
        }

        user.setEmailVerified(true);
        user.setEmailVerificationCodeHash(null);
        user.setEmailVerificationExpiresAt(null);

        return issueTokens(user);
    }

    public MessageResponse resendVerification(ResendVerificationRequest request) {
        String normalizedEmail = SecurityTokenUtil.normalizeEmail(request.email());
        Optional<User> optionalUser = userRepository.findByEmail(normalizedEmail);

        if (optionalUser.isPresent()) {
            User user = optionalUser.get();
            if (!user.isEmailVerified()) {
                String newCode = SecurityTokenUtil.generateSixDigitCode();
                user.setEmailVerificationCodeHash(SecurityTokenUtil.sha256Hex(newCode));
                user.setEmailVerificationExpiresAt(Instant.now().plus(VERIFICATION_CODE_TTL));
                userRepository.save(user);

                // Observer Pattern (Publisher): Reuse UserRegisteredEvent to notify the email listener.
                eventPublisher.publishEvent(new UserRegisteredEvent(
                        user.getUserId(),
                        user.getEmail(),
                        user.getFullName(),
                        newCode
                ));
            }
        }

        return new MessageResponse("If an unverified account exists for this email, a verification code has been sent");
    }

    public AuthResponse login(LoginRequest request) {
        String normalizedEmail = SecurityTokenUtil.normalizeEmail(request.email());
        User user = userRepository.findByEmail(normalizedEmail)
                .orElseThrow(() -> new UnauthorizedException("Invalid email or password"));

        if (user.getPasswordHash() == null || !passwordEncoder.matches(request.password(), user.getPasswordHash())) {
            throw new UnauthorizedException("Invalid email or password");
        }

        if (!user.isEmailVerified()) {
            throw new UnauthorizedException("Email address is not verified");
        }

        return issueTokens(user);
    }

    public AuthResponse refresh(RefreshTokenRequest request) {
        String rawRefreshToken = request.refreshToken();
        String userId = jwtService.parseAndValidateRefreshTokenUserId(rawRefreshToken);

        User user = userRepository.findById(userId)
                .orElseThrow(() -> new UnauthorizedException("Invalid or revoked refresh token"));

        String storedHash = user.getRefreshTokenHash();
        String incomingHash = SecurityTokenUtil.sha256Hex(rawRefreshToken);

        if (storedHash == null || !MessageDigest.isEqual(
                storedHash.getBytes(StandardCharsets.UTF_8),
                incomingHash.getBytes(StandardCharsets.UTF_8)
        )) {
            if (storedHash != null) {
                user.setRefreshTokenHash(null);
                userRepository.save(user);
            }
            throw new UnauthorizedException("Invalid or revoked refresh token");
        }

        return issueTokens(user);
    }

    public MessageResponse logout(String userId) {
        User user = userRepository.findById(userId)
                .orElseThrow(() -> new UnauthorizedException("User not found"));
        user.setRefreshTokenHash(null);
        userRepository.save(user);
        return new MessageResponse("Logged out successfully");
    }

    public MessageResponse forgotPassword(ForgotPasswordRequest request) {
        String normalizedEmail = SecurityTokenUtil.normalizeEmail(request.email());
        userRepository.findByEmail(normalizedEmail).ifPresent(user -> {
            String rawResetToken = SecurityTokenUtil.generateRandomToken();
            user.setPasswordResetTokenHash(SecurityTokenUtil.sha256Hex(rawResetToken));
            user.setPasswordResetExpiresAt(Instant.now().plus(PASSWORD_RESET_TTL));
            userRepository.save(user);
            emailService.sendPasswordResetEmail(user.getEmail(), user.getFullName(), rawResetToken);
        });

        return new MessageResponse("If an account exists for this email, a password reset link has been sent");
    }

    public MessageResponse resetPassword(ResetPasswordRequest request) {
        String tokenHash = SecurityTokenUtil.sha256Hex(request.token());
        User user = userRepository.findByPasswordResetTokenHash(tokenHash)
                .orElseThrow(() -> new BadRequestException("Invalid or expired password reset token"));

        if (user.getPasswordResetExpiresAt() == null || user.getPasswordResetExpiresAt().isBefore(Instant.now())) {
            throw new BadRequestException("Invalid or expired password reset token");
        }

        user.setPasswordHash(passwordEncoder.encode(request.newPassword()));
        user.setPasswordResetTokenHash(null);
        user.setPasswordResetExpiresAt(null);
        user.setRefreshTokenHash(null);
        userRepository.save(user);

        return new MessageResponse("Password reset successfully");
    }

    public AuthResponse loginWithGoogle(GoogleLoginRequest request) {
        GoogleTokenVerifierService.GoogleUserInfo googleUser = googleTokenVerifierService.verifyIdToken(request.idToken());
        String normalizedEmail = SecurityTokenUtil.normalizeEmail(googleUser.email());

        User user = userRepository.findByEmail(normalizedEmail).orElseGet(() -> {
            User newUser = User.builder()
                    .fullName(googleUser.fullName())
                    .email(normalizedEmail)
                    .role(Role.CUSTOMER)
                    .isEmailVerified(true)
                    .build();
            return userRepository.save(newUser);
        });

        if (!user.isEmailVerified()) {
            user.setEmailVerified(true);
            user.setEmailVerificationCodeHash(null);
            user.setEmailVerificationExpiresAt(null);
        }

        return issueTokens(user);
    }

    public UserResponse createPrivilegedUser(CreatePrivilegedUserRequest request) {
        if (request.role() != Role.ADMIN && request.role() != Role.DISPATCHER) {
            throw new BadRequestException("Admin provisioning endpoint only creates ADMIN or DISPATCHER accounts");
        }

        String normalizedEmail = SecurityTokenUtil.normalizeEmail(request.email());
        String normalizedPhone = SecurityTokenUtil.normalizeOptionalText(request.phoneNumber());
        String normalizedCompany = SecurityTokenUtil.normalizeOptionalText(request.companyName());

        if (userRepository.existsByEmail(normalizedEmail)) {
            throw new ConflictException("Email is already registered");
        }
        if (normalizedPhone != null && userRepository.existsByPhoneNumber(normalizedPhone)) {
            throw new ConflictException("Phone number is already registered");
        }

        User user = User.builder()
                .fullName(request.fullName().trim())
                .email(normalizedEmail)
                .passwordHash(passwordEncoder.encode(request.password()))
                .role(request.role())
                .companyName(normalizedCompany)
                .phoneNumber(normalizedPhone)
                .isEmailVerified(true)
                .build();

        try {
            return UserResponse.from(userRepository.save(user));
        } catch (DuplicateKeyException ex) {
            throw new ConflictException("Email or phone number is already registered");
        }
    }

    private AuthResponse issueTokens(User user) {
        String accessToken = jwtService.generateAccessToken(user);
        String refreshToken = jwtService.generateRefreshToken(user);
        user.setRefreshTokenHash(SecurityTokenUtil.sha256Hex(refreshToken));
        User savedUser = userRepository.save(user);

        UserSummaryResponse summary = new UserSummaryResponse(
                savedUser.getUserId(),
                savedUser.getFullName(),
                savedUser.getRole(),
                savedUser.getEmail()
        );
        return new AuthResponse(
                accessToken,
                refreshToken,
                "Bearer",
                jwtService.getAccessExpirationSeconds(),
                summary
        );
    }
}
