package com.dto.user;

import com.entity.enums.Gender;
import com.entity.enums.Permission;
import com.entity.enums.Role;

import java.time.LocalDate;
import java.util.List;

public record UserResponse(Long id, String name, String email, Gender gender, LocalDate dateOfBirth,
                           List<Role> roles, List<Permission> permissions) {
}
