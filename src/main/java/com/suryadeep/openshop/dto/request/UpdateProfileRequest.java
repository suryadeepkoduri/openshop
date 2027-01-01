package com.suryadeep.openshop.dto.request;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;
import lombok.Data;

@Data
public class UpdateProfileRequest {
    @NotBlank(message = "Username shouldn't be empty")
    @Size(max = 100, message = "Username must be at most 100 characters")
    private String username;
}
