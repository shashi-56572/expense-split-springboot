package com.shashi.expensesplit.repository;

import java.util.List;

import org.springframework.data.jpa.repository.JpaRepository;

import com.shashi.expensesplit.model.Group;

/**
 * Database access for groups.
 */
public interface GroupRepository extends JpaRepository<Group, Long> {

    /**
     * Only the groups this user is a member of.
     * The name builds the query: join group_member and filter where user_id = ?
     * This way every user only sees their own groups (security + a clean UI).
     */
    List<Group> findByMembers_IdOrderByIdDesc(Long userId);
}
