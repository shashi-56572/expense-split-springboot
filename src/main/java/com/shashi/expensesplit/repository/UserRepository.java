package com.shashi.expensesplit.repository;

import java.util.Optional;

import org.springframework.data.jpa.repository.JpaRepository;

import com.shashi.expensesplit.model.User;

/**
 * Repository = the door to the database.
 * Extending JpaRepository gives save(), findAll(), findById(), delete() for free.
 * No SQL needed: Spring reads the method name and builds the query.
 */
public interface UserRepository extends JpaRepository<User, Long> {

    // This method name becomes the query: SELECT * FROM app_user WHERE email = ?
    Optional<User> findByEmail(String email);

    // A COUNT(*) > 0 query
    boolean existsByEmail(String email);
}
