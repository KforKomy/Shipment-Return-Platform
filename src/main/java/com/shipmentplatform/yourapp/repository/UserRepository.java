package com.shipmentplatform.yourapp.repository;

import com.shipmentplatform.yourapp.model.Role;
import com.shipmentplatform.yourapp.model.User;
import org.springframework.data.mongodb.repository.MongoRepository;

import java.util.Optional;

public interface UserRepository extends MongoRepository<User, String> {

    Optional<User> findByEmail(String email);

    boolean existsByEmail(String email);

    boolean existsByPhoneNumber(String phoneNumber);

    boolean existsByRole(Role role);

    Optional<User> findByPasswordResetTokenHash(String passwordResetTokenHash);
}
