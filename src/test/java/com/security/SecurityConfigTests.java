package com.security;

import com.AcceptanceTest;
import org.junit.jupiter.api.Test;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.test.context.bean.override.mockito.MockitoSpyBean;

import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.verify;
import static org.springframework.http.HttpMethod.GET;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.header;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

class SecurityConfigTests extends AcceptanceTest {

    @MockitoSpyBean
    private PasswordEncoder passwordEncoder;

    @Test
    void spendsTheSameHashingWorkOnUnknownEmails() throws Exception {
        mockMvc.perform(post("/auth/login").contentType(MediaType.APPLICATION_JSON).content("""
                        {"email": "nobody@example.com", "password": "correct-horse"}"""))
                .andExpect(status().isUnauthorized());

        verify(passwordEncoder).matches(eq("correct-horse"), anyString());
    }

    @Test
    void sendsProtectiveHeaders() throws Exception {
        mockMvc.perform(get("/actuator/health").secure(true))
                .andExpect(header().string("X-Frame-Options", "DENY"))
                .andExpect(header().string("X-Content-Type-Options", "nosniff"))
                .andExpect(header().string("Strict-Transport-Security", "max-age=31536000 ; includeSubDomains"));
    }

    @Test
    void opensHotelPagesForReadingOnly() throws Exception {
        mockMvc.perform(get("/hotels/999999/info")).andExpect(status().isBadRequest());
        mockMvc.perform(post("/hotels/999999/info")).andExpect(status().isUnauthorized());
    }

    @Test
    void keepsUnlistedPathsClosedForSignedInUsers() throws Exception {
        callAs(createUser("Asha"), GET, "/actuator/metrics")
                .andExpect(status().isForbidden())
                .andExpect(header().string(HttpHeaders.CONTENT_TYPE, MediaType.APPLICATION_JSON_VALUE))
                .andExpect(jsonPath("$.error.status").value("FORBIDDEN"));
    }
}
