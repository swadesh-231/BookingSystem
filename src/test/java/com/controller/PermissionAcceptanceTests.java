package com.controller;

import com.AcceptanceTest;
import com.entity.enums.Permission;
import com.entity.enums.Role;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.beans.factory.annotation.Qualifier;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.method.HandlerMethod;
import org.springframework.web.servlet.mvc.method.annotation.RequestMappingHandlerMapping;

import java.util.Arrays;
import java.util.HashSet;
import java.util.Set;

import static org.assertj.core.api.Assertions.assertThat;
import static org.hamcrest.Matchers.contains;
import static org.hamcrest.Matchers.hasItem;
import static org.hamcrest.Matchers.hasItems;
import static org.hamcrest.Matchers.not;
import static org.springframework.http.HttpMethod.GET;
import static org.springframework.http.HttpMethod.POST;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

class PermissionAcceptanceTests extends AcceptanceTest {

    @Autowired
    @Qualifier("requestMappingHandlerMapping")
    private RequestMappingHandlerMapping handlerMapping;

    @Test
    void everyProtectedEndpointAsksForOneKnownPermission() {
        Set<String> used = new HashSet<>();
        handlerMapping.getHandlerMethods().forEach((mapping, handler) -> {
            String path = mapping.getPatternValues().iterator().next();
            if (path.startsWith("/admin/") || path.startsWith("/users/") || path.startsWith("/bookings/")) {
                used.add(permissionOf(handler));
            }
        });

        assertThat(used).containsExactlyInAnyOrderElementsOf(
                Arrays.stream(Permission.values()).map(Enum::name).toList());
    }

    @Test
    void profileTellsRolesAndPermissions() throws Exception {
        callAs(createUser("Asha"), GET, "/users/profile")
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.roles").value(contains("GUEST")))
                .andExpect(jsonPath("$.data.permissions").value(hasItems("BOOKING_CREATE", "PROFILE_READ")))
                .andExpect(jsonPath("$.data.permissions").value(not(hasItem("HOTEL_WRITE"))));

        callAs(createUser("Ravi", Role.HOTEL_MANAGER), GET, "/users/profile")
                .andExpect(jsonPath("$.data.roles").value(contains("GUEST", "HOTEL_MANAGER")))
                .andExpect(jsonPath("$.data.permissions").value(hasItems("BOOKING_CREATE", "HOTEL_WRITE")));
    }

    @Test
    void checksThePermissionBehindTheRole() throws Exception {
        Long managerOnly = createUser("Manager", Role.HOTEL_MANAGER);
        jdbc.update("delete from user_roles where role = 'GUEST'");

        callAs(managerOnly, GET, "/admin/hotels").andExpect(status().isOk());
        callAs(managerOnly, GET, "/users/myBookings")
                .andExpect(status().isForbidden())
                .andExpect(jsonPath("$.error.status").value("FORBIDDEN"));
        callAs(managerOnly, POST, "/bookings/1/cancel").andExpect(status().isForbidden());
    }

    private String permissionOf(HandlerMethod handler) {
        PreAuthorize rule = handler.getMethodAnnotation(PreAuthorize.class);
        assertThat(rule).as(handler.getShortLogMessage()).isNotNull();
        assertThat(rule.value()).matches("hasAuthority\\('[A-Z_]+'\\)");
        return rule.value().replaceAll(".*'(.*)'.*", "$1");
    }
}
