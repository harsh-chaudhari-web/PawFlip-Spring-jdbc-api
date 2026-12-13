package com.pawflip.api.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;

public record UpdateProfileRequest(

    @NotBlank(message = "Username is required")
    @Size(min = 3, max = 50, message = "Username must be 3 to 50 characters")
    @Pattern(regexp = "^\\s*[A-Za-z0-9_.-]+\\s*$",
             message = "Username may contain only letters, digits, '.', '_' and '-'")
    String username

) {}
