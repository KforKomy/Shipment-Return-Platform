package com.shipmentplatform.yourapp.auth.model;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;
import org.springframework.data.annotation.CreatedDate;
import org.springframework.data.annotation.Id;
import org.springframework.data.annotation.LastModifiedDate;
import org.springframework.data.mongodb.core.index.Indexed;
import org.springframework.data.mongodb.core.mapping.Document;

import java.time.Instant;

@Getter
@Setter
@Builder
@NoArgsConstructor
@AllArgsConstructor
@Document(collection = "users")
public class User {

    @Id
    private String userId;

    private String fullName;

    @Indexed(unique = true)
    private String email;

    private String passwordHash;

    @Builder.Default
    private Role role = Role.CUSTOMER;

    private String companyName;

    @Indexed(unique = true, sparse = true)
    private String phoneNumber;

    @Builder.Default
    private boolean isEmailVerified = false;

    private String emailVerificationCodeHash;

    private Instant emailVerificationExpiresAt;

    private String passwordResetTokenHash;

    private Instant passwordResetExpiresAt;

    private String refreshTokenHash;

    @CreatedDate
    private Instant createdAt;

    @LastModifiedDate
    private Instant updatedAt;
}
