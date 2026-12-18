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
 * Expense = one spend. For example "Pizza 900 rupees, paid by Shashi, split between 3 people".
 */
@Entity
@Table(name = "expense")
public class Expense {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    // Which group this expense belongs to. @ManyToOne = many expenses, one group.
    @ManyToOne(optional = false, fetch = FetchType.EAGER)
    @JoinColumn(name = "group_id", nullable = false)
    private Group group;

    // Who paid. The user's id goes into the "paid_by" column.
    @ManyToOne(optional = false, fetch = FetchType.EAGER)
    @JoinColumn(name = "paid_by", nullable = false)
    private User paidBy;

    @Column(nullable = false, length = 200)
    private String description;

    /**
     * Money is always kept in BigDecimal, never in double.
     * With double, 0.1 + 0.2 gives 0.30000000000000004, which is wrong for money.
     * precision=12, scale=2 means 12 digits in total, 2 after the decimal point (like 99999999.99).
     */
    @Column(nullable = false, precision = 12, scale = 2)
    private BigDecimal amount;

    @Column(nullable = false)
    private LocalDate spentOn;

    /**
     * One expense has many shares, one per participant.
     * cascade = ALL means saving the expense saves its shares too.
     * orphanRemoval = true means removing a share also deletes it from the database.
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

    // Helper to add a share (it sets the expense reference itself)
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
