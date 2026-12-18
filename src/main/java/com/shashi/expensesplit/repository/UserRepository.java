package com.shashi.expensesplit.repository;

import java.util.Optional;

import org.springframework.data.jpa.repository.JpaRepository;

import com.shashi.expensesplit.model.User;

/**
 * Repository = database se baat karne ka darwaza.
 * JpaRepository extend karne se save(), findAll(), findById(), delete() sab free me mil jate hain.
 * Humein SQL likhne ki zaroorat nahi - Spring method ka naam padhkar query bana deta hai.
 */
public interface UserRepository extends JpaRepository<User, Long> {

    // Ye method naam se hi query ban jayega: SELECT * FROM app_user WHERE email = ?
    Optional<User> findByEmail(String email);

    // COUNT(*) > 0 wali query
    boolean existsByEmail(String email);
}
