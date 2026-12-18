package com.shashi.expensesplit.model;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;

import javax.persistence.CascadeType;
import javax.persistence.Column;
import javax.persistence.Entity;
import javax.persistence.FetchType;
import javax.persistence.GeneratedValue;
import javax.persistence.GenerationType;
import javax.persistence.Id;
import javax.persistence.JoinColumn;
import javax.persistence.ManyToOne;
import javax.persistence.OneToMany;
import javax.persistence.Table;

/**
 * Expense = ek kharcha. Jaise "Pizza 900 rupaye, Shashi ne paya, 3 logon me split".
 */
@Entity
@Table(name = "expense")
public class Expense {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    // Kis group ka kharcha hai. @ManyToOne = bahut expenses, ek group.
    @ManyToOne(optional = false, fetch = FetchType.EAGER)
    @JoinColumn(name = "group_id", nullable = false)
    private Group group;

    // Kisne paisa diya (paid by). Ye user ka id "paid_by" column me jayega.
    @ManyToOne(optional = false, fetch = FetchType.EAGER)
    @JoinColumn(name = "paid_by", nullable = false)
    private User paidBy;

    @Column(nullable = false, length = 200)
    private String description;

    /**
     * Paisa hamesha BigDecimal me rakhte hain, double me nahi.
     * double me 0.1 + 0.2 = 0.30000000000000004 aata hai, jo paise ke liye galat hai.
     * precision=12, scale=2 matlab total 12 digit, decimal ke baad 2 digit (jaise 99999999.99).
     */
    @Column(nullable = false, precision = 12, scale = 2)
    private BigDecimal amount;

    @Column(nullable = false)
    private LocalDate spentOn;

    /**
     * Ek expense ke kai hisse (shares) hote hain - har participant ka ek hissa.
     * cascade = ALL matlab expense save karo to uske shares bhi khud save ho jayein.
     * orphanRemoval = true matlab share hata do to database se bhi delete ho jaye.
     */
    @OneToMany(mappedBy = "expense", cascade = CascadeType.ALL, orphanRemoval = true, fetch = FetchType.EAGER)
    private List<ExpenseShare> shares = new ArrayList<>();

    public Expense() {
    }

    public Expense(Group group, User paidBy, String description, BigDecimal amount, LocalDate spentOn) {
        this.group = group;
        this.paidBy = paidBy;
        this.description = description;
        this.amount = amount;
        this.spentOn = spentOn;
    }

    // Ek share add karne ka helper (expense ka reference khud set kar deta hai)
    public void addShare(ExpenseShare share) {
        share.setExpense(this);
        this.shares.add(share);
    }

    public Long getId() {
        return id;
    }

    public void setId(Long id) {
        this.id = id;
    }

    public Group getGroup() {
        return group;
    }

    public void setGroup(Group group) {
        this.group = group;
    }

    public User getPaidBy() {
        return paidBy;
    }

    public void setPaidBy(User paidBy) {
        this.paidBy = paidBy;
    }

    public String getDescription() {
        return description;
    }

    public void setDescription(String description) {
        this.description = description;
    }

    public BigDecimal getAmount() {
        return amount;
    }

    public void setAmount(BigDecimal amount) {
        this.amount = amount;
    }

    public LocalDate getSpentOn() {
        return spentOn;
    }

    public void setSpentOn(LocalDate spentOn) {
        this.spentOn = spentOn;
    }

    public List<ExpenseShare> getShares() {
        return shares;
    }

    public void setShares(List<ExpenseShare> shares) {
        this.shares = shares;
    }
}
