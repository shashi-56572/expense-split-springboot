package com.shashi.expensesplit.dto;

import java.util.ArrayList;
import java.util.List;

import com.shashi.expensesplit.model.Group;
import com.shashi.expensesplit.model.User;

/**
 * Group response: id, name and its members.
 */
public class GroupDto {

    public Long id;
    public String name;
    public List<UserDto> members = new ArrayList<>();

    public GroupDto(Long id, String name, List<UserDto> members) {
        this.id = id;
        this.name = name;
        this.members = members;
    }

    public static GroupDto from(Group group) {
        List<UserDto> members = new ArrayList<>();
        for (User user : group.getMembers()) {
            members.add(UserDto.from(user));
        }
        return new GroupDto(group.getId(), group.getName(), members);
    }
}
