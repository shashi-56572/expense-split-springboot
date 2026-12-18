package com.shashi.expensesplit.model;

import java.util.LinkedHashSet;
import java.util.Set;

import javax.persistence.Column;
import javax.persistence.Entity;
import javax.persistence.FetchType;
import javax.persistence.GeneratedValue;
import javax.persistence.GenerationType;
import javax.persistence.Id;
import javax.persistence.JoinColumn;
import javax.persistence.JoinTable;
import javax.persistence.ManyToMany;
import javax.persistence.Table;

/**
 * Group = a set of people who split expenses together
 * (for example "Flat 302", "Goa Trip", "Office Lunch").
 */
@Entity
@Table(name = "expense_group") // "group" is a reserved word in SQL too, hence expense_group
public class Group {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(nullable = false, length = 100)
    private String name;

    /**
     * A group has many members, and a user can be in many groups.
     * That is why @ManyToMany. It creates a join table "group_member"
     * holding only (group_id, user_id) rows.
     * FetchType.EAGER loads the members together with the group
     * (simple for small data, and avoids lazy-loading errors).
     */
    @ManyToMany(fetch = FetchType.EAGER)
    @JoinTable(
            name = "group_member",
            joinColumns = @JoinColumn(name = "group_id"),
            inverseJoinColumns = @JoinColumn(name = "user_id"))
    private Set<User> members = new LinkedHashSet<>();

    public Group() {
    }

    public Group(String name) {
        this.name = name;
    }

    // Small helper to add a member
    public void addMember(User user) {
        this.members.add(user);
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

    public Set<User> getMembers() {
        return members;
    }

    public void setMembers(Set<User> members) {
        this.members = members;
    }
}
