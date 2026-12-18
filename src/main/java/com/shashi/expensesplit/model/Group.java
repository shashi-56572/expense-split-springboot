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
 * Group = logon ka ek jhund jinke beech kharcha split hota hai
 * (jaise "Flat 302", "Goa Trip", "Office Lunch").
 */
@Entity
@Table(name = "expense_group") // "group" bhi SQL me reserved word hai, isliye expense_group
public class Group {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(nullable = false, length = 100)
    private String name;

    /**
     * Ek group me bahut members hote hain, aur ek user bahut groups me ho sakta hai.
     * Isliye @ManyToMany. Iske liye ek beech ka table "group_member" banega
     * jisme sirf (group_id, user_id) ki rows hongi.
     * FetchType.EAGER = group load hote hi members bhi load ho jayein
     * (chhote data me simple rehta hai, lazy-loading ki error nahi aati).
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

    // Ek member add karne ka chhota helper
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
