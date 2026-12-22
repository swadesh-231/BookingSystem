package com.controller;

import com.AcceptanceTest;
import com.jayway.jsonpath.JsonPath;
import com.nimbusds.jose.JOSEException;
import com.nimbusds.jose.JWSAlgorithm;
import com.nimbusds.jose.JWSHeader;
import com.nimbusds.jose.crypto.MACSigner;
import com.nimbusds.jwt.JWTClaimsSet;
import com.nimbusds.jwt.SignedJWT;
import jakarta.persistence.EntityManager;
import jakarta.servlet.http.Cookie;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;
import org.junit.jupiter.params.provider.ValueSource;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.test.web.servlet.MvcResult;
import org.springframework.test.web.servlet.ResultActions;
import org.springframework.transaction.annotation.Transactional;

import java.time.Instant;
import java.util.Date;

import static org.assertj.core.api.Assertions.assertThat;
import static org.hamcrest.Matchers.containsString;
import static org.hamcrest.Matchers.hasItem;
import static org.hamcrest.Matchers.not;
import static org.hamcrest.Matchers.startsWith;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.content;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.cookie;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@Transactional
class AuthAcceptanceTests extends AcceptanceTest {

    private static final String ACCESS_SECRET = "test-access-secret-that-is-at-least-32-bytes";
    private static final String PROTECTED_PATH = "/users/no-such-path";

    @Autowired
    private JdbcTemplate jdbcTemplate;

    @Autowired
    private EntityManager entityManager;

    @Test
    void signsUpGuestWithHashedPassword() throws Exception {
        signUp("Asha", "asha@example.com", "correct-horse")
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.data.id").isNumber())
                .andExpect(jsonPath("$.data.name").value("Asha"))
                .andExpect(jsonPath("$.data.email").value("asha@example.com"))
                .andExpect(content().string(not(containsString("password"))));

        assertThat(jdbcTemplate.queryForObject("select password from users where email = 'asha@example.com'", String.class))
                .startsWith("$2");
        assertThat(jdbcTemplate.queryForList("select role from user_roles", String.class)).containsExactly("GUEST");
    }

    @Test
    void ignoresRolesSentBySignUpClient() throws Exception {
        postJson("/auth/signup", """
                {"name": "Asha", "email": "asha@example.com", "password": "correct-horse", "roles": ["HOTEL_MANAGER"]}""")
                .andExpect(status().isCreated());

        assertThat(jdbcTemplate.queryForList("select role from user_roles", String.class)).containsExactly("GUEST");
    }

    @Test
    void rejectsEmailThatDiffersOnlyInCase() throws Exception {
        signUp("Asha", "a@x.com", "correct-horse").andExpect(status().isCreated());

        signUp("Other", "A@x.com", "correct-horse")
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.error.status").value("CONFLICT"));
    }

    @ParameterizedTest
    @CsvSource({
            "'', a@x.com, correct-horse, name",
            "As\\u0000ha, a@x.com, correct-horse, name",
            "Asha, not-an-email, correct-horse, email",
            "Asha, a@x.com, short, password",
            "Asha, a@x.com, ééééééééééééééééééééééééééééééééééééé, password"
    })
    void rejectsInvalidSignUp(String name, String email, String password, String field) throws Exception {
        signUp(name, email, password)
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.error.subErrors").value(hasItem(startsWith(field + ": "))));
    }

    @Test
    void logsInWithAccessTokenAndRefreshCookie() throws Exception {
        signUp("Asha", "asha@example.com", "correct-horse");

        logIn("ASHA@example.com", "correct-horse")
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.accessToken").isNotEmpty())
                .andExpect(jsonPath("$.data.refreshToken").doesNotExist())
                .andExpect(cookie().httpOnly("refreshToken", true))
                .andExpect(cookie().secure("refreshToken", true))
                .andExpect(cookie().sameSite("refreshToken", "Strict"))
                .andExpect(cookie().path("refreshToken", "/api/v1/auth"))
                .andExpect(cookie().maxAge("refreshToken", 3600));
    }

    @Test
    void answersTheSameForWrongPasswordAndUnknownEmail() throws Exception {
        signUp("Asha", "asha@example.com", "correct-horse");

        for (ResultActions attempt : new ResultActions[]{
                logIn("asha@example.com", "wrong-password"),
                logIn("nobody@example.com", "correct-horse"),
                logIn("asha@example.com", "x".repeat(100))}) {
            attempt.andExpect(status().isUnauthorized())
                    .andExpect(jsonPath("$.error.status").value("UNAUTHORIZED"))
                    .andExpect(jsonPath("$.error.message").value("Invalid email or password"))
                    .andExpect(cookie().doesNotExist("refreshToken"));
        }
    }

    @Test
    void refreshesAccessTokenFromCookie() throws Exception {
        MvcResult login = signUpAndLogIn("asha@example.com");

        MvcResult refresh = mockMvc.perform(post("/auth/refresh").cookie(login.getResponse().getCookie("refreshToken")))
                .andExpect(status().isOk())
                .andReturn();

        expectAuthenticated(accessTokenOf(refresh));
    }

    @Test
    void rejectsRefreshForDeletedUser() throws Exception {
        MvcResult login = signUpAndLogIn("asha@example.com");
        jdbcTemplate.update("delete from user_roles");
        jdbcTemplate.update("delete from users where email = 'asha@example.com'");
        entityManager.clear();

        expectUnauthorized(mockMvc.perform(post("/auth/refresh").cookie(login.getResponse().getCookie("refreshToken"))));
    }

    @Test
    void rejectsRefreshWithoutCookie() throws Exception {
        expectUnauthorized(mockMvc.perform(post("/auth/refresh")));
    }

    @Test
    void doesNotAcceptOneTokenKindAsTheOther() throws Exception {
        MvcResult login = signUpAndLogIn("asha@example.com");
        String refreshToken = login.getResponse().getCookie("refreshToken").getValue();

        expectUnauthorized(callWithToken(PROTECTED_PATH, refreshToken));
        expectUnauthorized(mockMvc.perform(post("/auth/refresh")
                .cookie(new Cookie("refreshToken", accessTokenOf(login)))));
    }

    @Test
    void authenticatesWithAccessToken() throws Exception {
        expectAuthenticated(accessTokenOf(signUpAndLogIn("asha@example.com")));
    }

    @Test
    void acceptsTokenUntilItExpires() throws Exception {
        signUp("Asha", "asha@example.com", "correct-horse");
        Long userId = userId("asha@example.com");

        expectAuthenticated(accessToken(userId, Instant.now().plusSeconds(30)));
        expectUnauthorized(callWithToken(PROTECTED_PATH, accessToken(userId, Instant.now().minusSeconds(1))));
    }

    @Test
    void rejectsTokenOfDeletedUser() throws Exception {
        expectUnauthorized(callWithToken(PROTECTED_PATH, accessToken(-1L, Instant.now().plusSeconds(60))));
    }

    @ParameterizedTest
    @ValueSource(strings = {"garbage", "", "a.b.c", "eyJhbGciOiJub25lIn0.eyJzdWIiOiIxIn0."})
    void rejectsMalformedToken(String token) throws Exception {
        expectUnauthorized(callWithToken(PROTECTED_PATH, token));
    }

    @Test
    void allowsLoginWithStaleAuthorizationHeader() throws Exception {
        signUp("Asha", "asha@example.com", "correct-horse");

        mockMvc.perform(post("/auth/login")
                        .header(HttpHeaders.AUTHORIZATION, "Bearer garbage")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(credentials("asha@example.com", "correct-horse")))
                .andExpect(status().isOk());
    }

    @Test
    void showsPublicPagesDespiteStaleToken() throws Exception {
        callWithToken("/v3/api-docs", accessToken(1L, Instant.now().minusSeconds(1))).andExpect(status().isOk());
        callWithToken("/hotels/999999/info", "garbage").andExpect(status().isBadRequest());
    }

    @Test
    void rejectsSignedTokensWithoutUsableClaims() throws Exception {
        signUp("Asha", "asha@example.com", "correct-horse");
        String userId = userId("asha@example.com").toString();
        Date later = Date.from(Instant.now().plusSeconds(60));

        expectAuthenticated(signed(new JWTClaimsSet.Builder().subject(userId).expirationTime(later).build()));
        for (JWTClaimsSet claims : new JWTClaimsSet[]{
                new JWTClaimsSet.Builder().subject(userId).build(),
                new JWTClaimsSet.Builder().expirationTime(later).build(),
                new JWTClaimsSet.Builder().subject("asha@example.com").expirationTime(later).build()}) {
            expectUnauthorized(callWithToken(PROTECTED_PATH, signed(claims)));
        }
    }

    @ParameterizedTest
    @ValueSource(strings = {"/admin/hotels", "/users/profile", "/bookings/1/status", "/actuator/metrics", "/unknown"})
    void requiresLoginOutsidePublicPaths(String path) throws Exception {
        expectUnauthorized(mockMvc.perform(get(path)));
    }

    @Test
    void keepsGuestsOutOfAdminPaths() throws Exception {
        String accessToken = accessTokenOf(signUpAndLogIn("asha@example.com"));

        callWithToken("/admin/no-such-path", accessToken)
                .andExpect(status().isForbidden())
                .andExpect(jsonPath("$.error.status").value("FORBIDDEN"));
    }

    @Test
    void appliesRoleChangeToExistingToken() throws Exception {
        String accessToken = accessTokenOf(signUpAndLogIn("asha@example.com"));

        jdbcTemplate.update("insert into user_roles (user_id, role) values (?, 'HOTEL_MANAGER')", userId("asha@example.com"));
        entityManager.clear();

        callWithToken("/admin/no-such-path", accessToken).andExpect(status().isNotFound());
    }

    private MvcResult signUpAndLogIn(String email) throws Exception {
        signUp("Asha", email, "correct-horse");
        return logIn(email, "correct-horse").andReturn();
    }

    private ResultActions signUp(String name, String email, String password) throws Exception {
        return postJson("/auth/signup", """
                {"name": "%s", "email": "%s", "password": "%s"}""".formatted(name, email, password));
    }

    private ResultActions logIn(String email, String password) throws Exception {
        return postJson("/auth/login", credentials(email, password));
    }

    private String credentials(String email, String password) {
        return """
                {"email": "%s", "password": "%s"}""".formatted(email, password);
    }

    private ResultActions postJson(String path, String body) throws Exception {
        return mockMvc.perform(post(path).contentType(MediaType.APPLICATION_JSON).content(body));
    }

    private ResultActions callWithToken(String path, String token) throws Exception {
        return mockMvc.perform(get(path).header(HttpHeaders.AUTHORIZATION, "Bearer " + token));
    }

    private void expectAuthenticated(String token) throws Exception {
        callWithToken(PROTECTED_PATH, token).andExpect(status().isNotFound());
    }

    private void expectUnauthorized(ResultActions result) throws Exception {
        result.andExpect(status().isUnauthorized())
                .andExpect(jsonPath("$.error.status").value("UNAUTHORIZED"));
    }

    private String accessTokenOf(MvcResult result) throws Exception {
        return JsonPath.read(result.getResponse().getContentAsString(), "$.data.accessToken");
    }

    private Long userId(String email) {
        return jdbcTemplate.queryForObject("select id from users where email = ?", Long.class, email);
    }

    private String accessToken(Long userId, Instant expiresAt) throws JOSEException {
        return signed(new JWTClaimsSet.Builder()
                .subject(userId.toString())
                .issueTime(Date.from(expiresAt.minusSeconds(600)))
                .expirationTime(Date.from(expiresAt))
                .build());
    }

    private String signed(JWTClaimsSet claims) throws JOSEException {
        SignedJWT token = new SignedJWT(new JWSHeader(JWSAlgorithm.HS256), claims);
        token.sign(new MACSigner(ACCESS_SECRET));
        return token.serialize();
    }
}
