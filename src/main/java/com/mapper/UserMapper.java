package com.mapper;

import com.dto.user.ProfileUpdateRequest;
import com.dto.user.UserResponse;
import com.entity.User;
import com.entity.enums.Permission;
import com.entity.enums.Role;
import org.mapstruct.BeanMapping;
import org.mapstruct.Mapper;
import org.mapstruct.Mapping;
import org.mapstruct.MappingConstants;
import org.mapstruct.MappingTarget;
import org.mapstruct.Named;
import org.mapstruct.NullValuePropertyMappingStrategy;

import java.util.List;
import java.util.Set;

@Mapper(componentModel = MappingConstants.ComponentModel.SPRING)
public interface UserMapper {

    @Mapping(target = "roles", source = "roles", qualifiedByName = "sortedRoles")
    @Mapping(target = "permissions", source = "roles", qualifiedByName = "permissionsOfRoles")
    UserResponse toResponse(User user);

    @Named("sortedRoles")
    default List<Role> sortedRoles(Set<Role> roles) {
        return roles.stream().sorted().toList();
    }

    @Named("permissionsOfRoles")
    default List<Permission> permissionsOfRoles(Set<Role> roles) {
        return roles.stream().flatMap(role -> role.getPermissions().stream()).distinct().sorted().toList();
    }

    @BeanMapping(nullValuePropertyMappingStrategy = NullValuePropertyMappingStrategy.IGNORE)
    @Mapping(target = "id", ignore = true)
    @Mapping(target = "email", ignore = true)
    @Mapping(target = "password", ignore = true)
    @Mapping(target = "roles", ignore = true)
    void update(ProfileUpdateRequest request, @MappingTarget User user);
}
