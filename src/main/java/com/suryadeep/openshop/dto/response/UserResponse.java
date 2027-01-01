package com.suryadeep.openshop.dto.response;


import com.suryadeep.openshop.entity.User;
import lombok.Data;

import java.util.List;

@Data
public class UserResponse {
    private long userId;
    private String username;
    private String email;
    private List<String> roles;

    public static UserResponse fromUser(User user) {
        UserResponse userResponse = new UserResponse();
        userResponse.setUserId(user.getId());
        userResponse.setUsername(user.getName());
        userResponse.setEmail(user.getEmail());
        userResponse.setRoles(user.getRoles() == null ? List.of() : user.getRoles().stream()
                .map(role -> role.getRoleName())
                .toList());
        return userResponse;
    }
}
