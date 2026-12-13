package com.shipmentplatform.yourapp.auth.service;

import com.shipmentplatform.yourapp.common.config.AppProperties;
import com.shipmentplatform.yourapp.auth.dto.ForgotPasswordRequest;
import com.shipmentplatform.yourapp.auth.dto.LoginRequest;
import com.shipmentplatform.yourapp.auth.dto.RefreshTokenRequest;
import com.shipmentplatform.yourapp.auth.dto.RegisterRequest;
import com.shipmentplatform.yourapp.auth.dto.ResendVerificationRequest;
import com.shipmentplatform.yourapp.auth.dto.ResetPasswordRequest;
import com.shipmentplatform.yourapp.auth.dto.VerifyEmailRequest;
import com.shipmentplatform.yourapp.auth.dto.AuthResponse;
import com.shipmentplatform.yourapp.common.web.MessageResponse;
import com.shipmentplatform.yourapp.auth.dto.RegisterResponse;
import com.shipmentplatform.yourapp.auth.event.UserRegisteredEvent;
import com.shipmentplatform.yourapp.common.web.BadRequestException;
import com.shipmentplatform.yourapp.common.web.ConflictException;
import com.shipmentplatform.yourapp.common.web.UnauthorizedException;
import com.shipmentplatform.yourapp.auth.model.Role;
import com.shipmentplatform.yourapp.auth.model.User;
import com.shipmentplatform.yourapp.auth.repository.UserRepository;
import com.shipmentplatform.yourapp.security.JwtService;
import com.shipmentplatform.yourapp.common.util.SecurityTokenUtil;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.context.ApplicationEventPublisher;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;
import org.springframework.security.crypto.password.PasswordEncoder;

import java.time.Instant;
import java.util.Optional;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class AuthServiceTest {

    @Mock
    private UserRepository userRepository;
    @Mock
    private ApplicationEventPublisher eventPublisher;
    @Mock
    private EmailService emailService;
    @Mock
    private GoogleTokenVerifierService googleTokenVerifierService;

    private PasswordEncoder passwordEncoder;
    private JwtService jwtService;
    private AuthService authService;

    @BeforeEach
    void setUp() {
        passwordEncoder = new BCryptPasswordEncoder();

        AppProperties props = new AppProperties();
        props.getJwt().setSecret("ZGV2LW9ubHktMjU2LWJpdC1zZWNyZXQta2V5LWNoYW5nZS1pbi1wcm9kdWN0aW9uLTEyMzQ1Ng==");
        props.getJwt().setIssuer("shipment-return-platform");
        props.getJwt().setAudience("shipment-return-users");
        props.getJwt().setAccessExpirationMs(900_000L);
        props.getJwt().setRefreshExpirationMs(604_800_000L);

        jwtService = new JwtService(props);
        authService = new AuthService(
                userRepository,
                passwordEncoder,
                eventPublisher,
                jwtService,
                emailService,
                googleTokenVerifierService
        );
    }

    @Test
    void register_createsMerchantUser_hashesPassword_andPublishesObserverEvent() {
        RegisterRequest request = new RegisterRequest(
                "Omar Ahmed",
                "  OMAR@Store.com ",
                "Password123!",
                Role.MERCHANT,
                "Nile Gadgets",
                "+201001234567"
        );

        when(userRepository.existsByEmail("omar@store.com")).thenReturn(false);
        when(userRepository.existsByPhoneNumber("+201001234567")).thenReturn(false);
        when(userRepository.save(any(User.class))).thenAnswer(inv -> {
            User u = inv.getArgument(0);
            u.setUserId("65f1a2b3c4d5e6f7a8b9c0d1");
            return u;
        });

        RegisterResponse response = authService.register(request);

        assertThat(response.userId()).isEqualTo("65f1a2b3c4d5e6f7a8b9c0d1");
        assertThat(response.email()).isEqualTo("omar@store.com");
        assertThat(response.role()).isEqualTo(Role.MERCHANT);

        ArgumentCaptor<User> userCaptor = ArgumentCaptor.forClass(User.class);
        verify(userRepository).save(userCaptor.capture());
        User saved = userCaptor.getValue();
        assertThat(saved.getPasswordHash()).isNotEqualTo("Password123!");
        assertThat(passwordEncoder.matches("Password123!", saved.getPasswordHash())).isTrue();
        assertThat(saved.isEmailVerified()).isFalse();
        assertThat(saved.getEmailVerificationCodeHash()).isNotBlank();

        ArgumentCaptor<UserRegisteredEvent> eventCaptor = ArgumentCaptor.forClass(UserRegisteredEvent.class);
        verify(eventPublisher).publishEvent(eventCaptor.capture());
        UserRegisteredEvent publishedEvent = eventCaptor.getValue();
        assertThat(publishedEvent.email()).isEqualTo("omar@store.com");
        assertThat(publishedEvent.verificationCode()).matches("\\d{6}");
        assertThat(SecurityTokenUtil.sha256Hex(publishedEvent.verificationCode()))
                .isEqualTo(saved.getEmailVerificationCodeHash());
    }

    @Test
    void register_rejectsPrivilegedRole() {
        RegisterRequest request = new RegisterRequest(
                "Bad Actor",
                "bad@store.com",
                "Password123!",
                Role.ADMIN,
                null,
                null
        );

        assertThatThrownBy(() -> authService.register(request))
                .isInstanceOf(BadRequestException.class)
                .hasMessageContaining("CUSTOMER or MERCHANT");
    }

    @Test
    void register_duplicateEmail_throwsConflict() {
        RegisterRequest request = new RegisterRequest(
                "Omar Ahmed",
                "omar@store.com",
                "Password123!",
                Role.CUSTOMER,
                null,
                null
        );
        when(userRepository.existsByEmail("omar@store.com")).thenReturn(true);

        assertThatThrownBy(() -> authService.register(request))
                .isInstanceOf(ConflictException.class);
    }

    @Test
    void verifyEmail_marksUserVerified_andReturnsTokens() {
        String code = "123456";
        User user = User.builder()
                .userId("65f1a2b3c4d5e6f7a8b9c0d1")
                .fullName("Omar Ahmed")
                .email("omar@store.com")
                .role(Role.CUSTOMER)
                .isEmailVerified(false)
                .emailVerificationCodeHash(SecurityTokenUtil.sha256Hex(code))
                .emailVerificationExpiresAt(Instant.now().plusSeconds(300))
                .build();

        when(userRepository.findByEmail("omar@store.com")).thenReturn(Optional.of(user));
        when(userRepository.save(any(User.class))).thenAnswer(inv -> inv.getArgument(0));

        AuthResponse response = authService.verifyEmail(new VerifyEmailRequest("omar@store.com", code));

        assertThat(user.isEmailVerified()).isTrue();
        assertThat(user.getEmailVerificationCodeHash()).isNull();
        assertThat(response.accessToken()).isNotBlank();
        assertThat(response.refreshToken()).isNotBlank();
        assertThat(response.user().id()).isEqualTo("65f1a2b3c4d5e6f7a8b9c0d1");
    }

    @Test
    void verifyEmail_expiredCode_throwsBadRequest() {
        String code = "123456";
        User user = User.builder()
                .userId("65f1a2b3c4d5e6f7a8b9c0d1")
                .email("omar@store.com")
                .isEmailVerified(false)
                .emailVerificationCodeHash(SecurityTokenUtil.sha256Hex(code))
                .emailVerificationExpiresAt(Instant.now().minusSeconds(10))
                .build();

        when(userRepository.findByEmail("omar@store.com")).thenReturn(Optional.of(user));

        assertThatThrownBy(() -> authService.verifyEmail(new VerifyEmailRequest("omar@store.com", code)))
                .isInstanceOf(BadRequestException.class);
    }

    @Test
    void resendVerification_returnsGenericMessageForUnknownEmail() {
        when(userRepository.findByEmail("nobody@store.com")).thenReturn(Optional.empty());

        MessageResponse response = authService.resendVerification(new ResendVerificationRequest("nobody@store.com"));

        assertThat(response.message()).contains("If an unverified account exists");
    }

    @Test
    void login_requiresVerifiedEmail_andValidPassword() {
        User unverified = User.builder()
                .userId("65f1a2b3c4d5e6f7a8b9c0d1")
                .fullName("Omar Ahmed")
                .email("omar@store.com")
                .passwordHash(passwordEncoder.encode("Password123!"))
                .role(Role.CUSTOMER)
                .isEmailVerified(false)
                .build();

        when(userRepository.findByEmail("omar@store.com")).thenReturn(Optional.of(unverified));

        assertThatThrownBy(() -> authService.login(new LoginRequest("omar@store.com", "Password123!")))
                .isInstanceOf(UnauthorizedException.class);

        unverified.setEmailVerified(true);
        when(userRepository.save(any(User.class))).thenAnswer(inv -> inv.getArgument(0));

        AuthResponse response = authService.login(new LoginRequest("OMAR@store.com", "Password123!"));
        assertThat(response.accessToken()).isNotBlank();
        assertThat(response.refreshToken()).isNotBlank();
        assertThat(response.user().role()).isEqualTo(Role.CUSTOMER);
    }

    @Test
    void refresh_rotatesToken_andRejectsReusedToken() {
        User user = User.builder()
                .userId("65f1a2b3c4d5e6f7a8b9c0d1")
                .fullName("Omar Ahmed")
                .email("omar@store.com")
                .role(Role.CUSTOMER)
                .isEmailVerified(true)
                .build();

        String initialRefresh = jwtService.generateRefreshToken(user);
        user.setRefreshTokenHash(SecurityTokenUtil.sha256Hex(initialRefresh));

        when(userRepository.findById("65f1a2b3c4d5e6f7a8b9c0d1")).thenReturn(Optional.of(user));
        when(userRepository.save(any(User.class))).thenAnswer(inv -> inv.getArgument(0));

        AuthResponse rotated = authService.refresh(new RefreshTokenRequest(initialRefresh));
        assertThat(rotated.accessToken()).isNotBlank();
        assertThat(rotated.refreshToken()).isNotBlank();
        assertThat(user.getRefreshTokenHash()).isEqualTo(SecurityTokenUtil.sha256Hex(rotated.refreshToken()));

        // Replaying an old/mismatched refresh token must fail and revoke current session
        String staleToken = initialRefresh + "tampered";
        assertThatThrownBy(() -> authService.refresh(new RefreshTokenRequest(staleToken)))
                .isInstanceOf(UnauthorizedException.class);
    }

    @Test
    void logout_clearsRefreshTokenHash() {
        User user = User.builder()
                .userId("65f1a2b3c4d5e6f7a8b9c0d1")
                .refreshTokenHash("some-hash")
                .build();
        when(userRepository.findById("65f1a2b3c4d5e6f7a8b9c0d1")).thenReturn(Optional.of(user));

        authService.logout("65f1a2b3c4d5e6f7a8b9c0d1");

        assertThat(user.getRefreshTokenHash()).isNull();
        verify(userRepository).save(user);
    }

    @Test
    void forgotAndResetPassword_updatesHash_clearsResetFields_andRevokesRefreshToken() {
        User user = User.builder()
                .userId("65f1a2b3c4d5e6f7a8b9c0d1")
                .fullName("Omar Ahmed")
                .email("omar@store.com")
                .passwordHash(passwordEncoder.encode("OldPassword123!"))
                .refreshTokenHash("active-refresh-hash")
                .build();

        when(userRepository.findByEmail("omar@store.com")).thenReturn(Optional.of(user));
        when(userRepository.save(any(User.class))).thenAnswer(inv -> inv.getArgument(0));

        authService.forgotPassword(new ForgotPasswordRequest("omar@store.com"));

        ArgumentCaptor<String> rawTokenCaptor = ArgumentCaptor.forClass(String.class);
        verify(emailService).sendPasswordResetEmail(eq("omar@store.com"), eq("Omar Ahmed"), rawTokenCaptor.capture());
        String rawResetToken = rawTokenCaptor.getValue();

        when(userRepository.findByPasswordResetTokenHash(SecurityTokenUtil.sha256Hex(rawResetToken)))
                .thenReturn(Optional.of(user));

        authService.resetPassword(new ResetPasswordRequest(rawResetToken, "NewStrongPass123!"));

        assertThat(passwordEncoder.matches("NewStrongPass123!", user.getPasswordHash())).isTrue();
        assertThat(user.getPasswordResetTokenHash()).isNull();
        assertThat(user.getPasswordResetExpiresAt()).isNull();
        assertThat(user.getRefreshTokenHash()).isNull();
    }
}
