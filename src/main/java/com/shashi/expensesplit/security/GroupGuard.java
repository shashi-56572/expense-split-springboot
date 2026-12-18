package com.shashi.expensesplit.security;

import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Component;

import com.shashi.expensesplit.model.Group;
import com.shashi.expensesplit.model.User;
import com.shashi.expensesplit.repository.GroupRepository;
import com.shashi.expensesplit.service.ApiException;

/**
 * The authorization rule lives in one place: "only members can see a group's data".
 *
 * Authentication vs Authorization:
 *  - Authentication = who you are (login)
 *  - Authorization  = what you are allowed to do (permission)
 * JWT does the login, this class checks the permission.
 */
@Component
public class GroupGuard {

    private final GroupRepository groupRepository;

    public GroupGuard(GroupRepository groupRepository) {
        this.groupRepository = groupRepository;
    }

    /** Load the group, and check that the logged in user is a member of it */
    public Group loadForMember(Long groupId) {
        Group group = groupRepository.findById(groupId)
                .orElseThrow(() -> new ApiException(HttpStatus.NOT_FOUND, "Group not found (id " + groupId + ")"));
        requireMember(group, SecurityUtils.currentUser());
        return group;
    }

    public void requireMember(Group group, User user) {
        // Compare members by id, not by object
        // (Hibernate can hand out two objects for the same row where == is false)
        boolean member = group.getMembers().stream()
                .anyMatch(m -> m.getId().equals(user.getId()));

        if (!member) {
            throw new ApiException(HttpStatus.FORBIDDEN, "You are not a member of this group");
        }
    }
}
