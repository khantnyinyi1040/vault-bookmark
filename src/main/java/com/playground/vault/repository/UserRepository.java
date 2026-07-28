package com.playground.vault.repository;

import com.playground.vault.entity.User;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.Optional;
import java.util.UUID;

@Repository
public interface UserRepository extends JpaRepository<User, UUID> {
    // Spring Data JPA automatically generates SQL: SELECT * FROM users WHERE email = ?
    Optional<User> findByEmail(String email);

    // Checks if a user already exists with this email during registration
    boolean existsByEmail(String email);
}
