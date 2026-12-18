package com.shashi.expensesplit.repository;

import java.util.List;

import org.springframework.data.jpa.repository.JpaRepository;

import com.shashi.expensesplit.model.Group;

/**
 * Group ke liye database access.
 */
public interface GroupRepository extends JpaRepository<Group, Long> {

    /**
     * Sirf wo groups jinke members me ye user hai.
     * Naam se hi query ban jati hai: group_member table se join karke where user_id = ?
     * Isse har user ko sirf apne groups dikhte hain (security + saaf UI).
     */
    List<Group> findByMembers_IdOrderByIdDesc(Long userId);
}
