package com.shashi.expensesplit.security;

import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Component;

import com.shashi.expensesplit.model.Group;
import com.shashi.expensesplit.model.User;
import com.shashi.expensesplit.repository.GroupRepository;
import com.shashi.expensesplit.service.ApiException;

/**
 * Authorization ka rule ek hi jagah: "is group ka data sirf uske members dekh sakte hain".
 *
 * Authentication vs Authorization:
 *  - Authentication = aap kaun ho (login)
 *  - Authorization  = aap kya kar sakte ho (permission)
 * JWT login karata hai, ye class permission check karti hai.
 */
@Component
public class GroupGuard {

    private final GroupRepository groupRepository;

    public GroupGuard(GroupRepository groupRepository) {
        this.groupRepository = groupRepository;
    }

    /** Group laao, aur check karo ki logged-in user us group ka member hai */
    public Group loadForMember(Long groupId) {
        Group group = groupRepository.findById(groupId)
                .orElseThrow(() -> new ApiException(HttpStatus.NOT_FOUND, "Group nahi mila (id " + groupId + ")"));
        requireMember(group, SecurityUtils.currentUser());
        return group;
    }

    public void requireMember(Group group, User user) {
        // Members ko id se compare karte hain, object se nahi
        // (Hibernate ke do object same row ke ho sakte hain par == false ho sakta hai)
        boolean member = group.getMembers().stream()
                .anyMatch(m -> m.getId().equals(user.getId()));

        if (!member) {
            throw new ApiException(HttpStatus.FORBIDDEN, "Aap is group ke member nahi hain");
        }
    }
}
