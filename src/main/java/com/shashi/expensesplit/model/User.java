package com.shashi.expensesplit.model;

import javax.persistence.Column;
import javax.persistence.Entity;
import javax.persistence.GeneratedValue;
import javax.persistence.GenerationType;
import javax.persistence.Id;
import javax.persistence.Table;

/**
 * User = ek insaan jo app use karta hai (group ka member + login karne wala account).
 * @Entity ka matlab: is class ka ek table database me banega.
 * Table ka naam "app_user" rakha hai kyunki "user" SQL me reserved word hai.
 */
@Entity
@Table(name = "app_user")
public class User {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(nullable = false, length = 100)
    private String name;

    // Email hi login ka username hai, isliye unique
    @Column(nullable = false, unique = true, length = 150)
    private String email;

    /**
     * Password kabhi plain text me save nahi karte.
     * Yahan BCrypt hash rehta hai, jaise "$2a$10$Xk...".
     * BCrypt ek hi password ka har baar alag hash banata hai (salt ki wajah se),
     * aur usko wapas password me badalna practically possible nahi hai.
     */
    @Column(nullable = false, length = 100)
    private String passwordHash;

    // JPA ko default constructor chahiye hota hai (Hibernate isse object banata hai)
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
