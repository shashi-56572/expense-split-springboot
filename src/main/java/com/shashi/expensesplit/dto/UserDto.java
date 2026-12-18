package com.shashi.expensesplit.dto;

import com.shashi.expensesplit.model.User;

/**
 * DTO = Data Transfer Object. Ye wahi data hai jo API bahar bhejti hai.
 * Entity ko seedha JSON me nahi bhejte, kyunki entity me database ki cheezein
 * (jaise lazy collections) hoti hain jo JSON banate waqt error ya extra data de deti hain.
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

    // Entity se DTO banane ka chhota helper
    public static UserDto from(User user) {
        return new UserDto(user.getId(), user.getName(), user.getEmail());
    }
}
