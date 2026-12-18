package com.shashi.expensesplit.dto;

import com.shashi.expensesplit.model.User;

/**
 * DTO = Data Transfer Object. This is the data the API sends out.
 * We never send an entity as JSON directly: an entity carries database concerns
 * (such as lazy collections) that cause errors or leak extra data while serialising.
 */
public class UserDto {

    public Long id;
    public String name;
    public String email;

    public UserDto(Long id, String name, String email) {
        this.id = id;
        this.name = name;
        this.email = email;
    }

    // Small helper that turns an entity into a DTO
    public static UserDto from(User user) {
        return new UserDto(user.getId(), user.getName(), user.getEmail());
    }
}
