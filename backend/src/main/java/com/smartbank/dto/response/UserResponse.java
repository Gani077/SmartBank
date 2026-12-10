package com.smartbank.dto.response;
import com.smartbank.entity.BankUser;
public record UserResponse(Long id, String fullName, String email, String role) {
    public static UserResponse from(BankUser user) {
        return new UserResponse(user.getId(), user.getFullName(), user.getEmail(), user.getRole());
    }
}
