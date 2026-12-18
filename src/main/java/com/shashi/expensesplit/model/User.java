package com.shashi.expensesplit.model;

import javax.persistence.Column;
import javax.persistence.Entity;
import javax.persistence.GeneratedValue;
import javax.persistence.GenerationType;
import javax.persistence.Id;
import javax.persistence.Table;

/**
 * User = a person using the app (a group member and a login account).
 * @Entity means: this class becomes a table in the database.
 * The table is named "app_user" because "user" is a reserved word in SQL.
 */
@Entity
@Table(name = "app_user")
public class User {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(nullable = false, length = 100)
    private String name;

    // Email is the login username, so it is unique
    @Column(nullable = false, unique = true, length = 150)
    private String email;

    /**
     * Passwords are never stored in plain text.
     * This holds the BCrypt hash, like "$2a$10$Xk...".
     * BCrypt produces a different hash for the same password every time (because of the salt),
     * and turning it back into the password is practically impossible.
     */
    @Column(nullable = false, length = 100)
    private String passwordHash;

    // JPA needs a default constructor (Hibernate uses it to create objects)
    public User() {
    }

    public User(String name, String email, String passwordHash) {
        this.name = name;
        this.email = email;
        this.passwordHash = passwordHash;
    }

    public Long getId() {
        return id;
    }

    public void setId(Long id) {
        this.id = id;
    }

    public String getName() {
        return name;
    }

    public void setName(String name) {
        this.name = name;
    }

    public String getEmail() {
        return email;
    }

    public void setEmail(String email) {
        this.email = email;
    }

    public String getPasswordHash() {
        return passwordHash;
    }

    public void setPasswordHash(String passwordHash) {
        this.passwordHash = passwordHash;
    }
}
