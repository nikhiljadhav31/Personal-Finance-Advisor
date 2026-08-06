package com.financeadvisor;

import com.fasterxml.jackson.databind.ObjectMapper;
import jakarta.servlet.http.Cookie;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.http.MediaType;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.web.servlet.MockMvc;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.csrf;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.delete;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@SpringBootTest
@AutoConfigureMockMvc
@ActiveProfiles("test")
class AuthAndOwnershipIntegrationTest {

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private ObjectMapper objectMapper;

    @Test
    void registerSetsHttpOnlyCookieAndRejectsDuplicateEmail() throws Exception {
        Cookie session = register("Alice", "alice@example.com", "secret123");
        assertThat(session.getValue()).isNotBlank();
        assertThat(session.isHttpOnly()).isTrue();

        mockMvc.perform(post("/api/auth/register")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"name":"Alice again","email":"alice@example.com","password":"secret123"}
                                """))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.success").value(false));
    }

    @Test
    void responseBodyNeverCarriesTheToken() throws Exception {
        String body = mockMvc.perform(post("/api/auth/register")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"name":"Erin","email":"erin@example.com","password":"secret123"}
                                """))
                .andExpect(status().isOk())
                .andReturn().getResponse().getContentAsString();
        assertThat(body).doesNotContain("token");
    }

    @Test
    void protectedEndpointsRequireAuthentication() throws Exception {
        mockMvc.perform(get("/api/expenses")).andExpect(status().isUnauthorized());
        mockMvc.perform(get("/api/expenses").cookie(new Cookie("access_token", "not-a-jwt")))
                .andExpect(status().isUnauthorized());
    }

    @Test
    void logoutExpiresTheCookieAndEndsTheSession() throws Exception {
        Cookie session = register("Frank", "frank@example.com", "secret123");

        Cookie cleared = mockMvc.perform(post("/api/auth/logout").cookie(session).with(csrf()))
                .andExpect(status().isOk())
                .andReturn().getResponse().getCookie("access_token");
        assertThat(cleared).isNotNull();
        assertThat(cleared.getMaxAge()).isZero();

        mockMvc.perform(get("/api/auth/me").cookie(cleared)).andExpect(status().isUnauthorized());
    }

    @Test
    void refreshIssuesANewCookieForAnActiveSession() throws Exception {
        Cookie session = register("Grace", "grace@example.com", "secret123");

        Cookie refreshed = mockMvc.perform(post("/api/auth/refresh").cookie(session).with(csrf()))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.email").value("grace@example.com"))
                .andReturn().getResponse().getCookie("access_token");
        assertThat(refreshed).isNotNull();
        assertThat(refreshed.getValue()).isNotBlank();

        mockMvc.perform(get("/api/auth/me").cookie(refreshed)).andExpect(status().isOk());
        mockMvc.perform(post("/api/auth/refresh").with(csrf())).andExpect(status().isUnauthorized());
    }

    @Test
    void stateChangingRequestsWithoutACsrfTokenAreRejected() throws Exception {
        Cookie session = register("Heidi", "heidi@example.com", "secret123");

        mockMvc.perform(post("/api/categories")
                        .cookie(session)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"name":"Utilities"}
                                """))
                .andExpect(status().isForbidden());
    }

    @Test
    void usersCannotReadOrDeleteAnotherUsersExpense() throws Exception {
        Cookie owner = register("Owner", "owner@example.com", "secret123");
        Cookie intruder = register("Intruder", "intruder@example.com", "secret123");

        long categoryId = createCategory(owner, "Groceries");
        long expenseId = createExpense(owner, categoryId, "25.00");

        mockMvc.perform(get("/api/expenses").cookie(intruder))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.length()").value(0));

        mockMvc.perform(delete("/api/expenses/" + expenseId).cookie(intruder).with(csrf()))
                .andExpect(status().isNotFound());

        mockMvc.perform(get("/api/expenses").cookie(owner))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.length()").value(1));
    }

    @Test
    void budgetRejectsOutOfRangeMonthWithBadRequest() throws Exception {
        Cookie session = register("Bob", "bob@example.com", "secret123");
        long categoryId = createCategory(session, "Travel");

        mockMvc.perform(post("/api/budgets")
                        .cookie(session)
                        .with(csrf())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"categoryId":%d,"limitAmount":100.00,"month":13,"year":2026}
                                """.formatted(categoryId)))
                .andExpect(status().isBadRequest());
    }

    @Test
    void budgetReportsSpendAndPercentageForItsPeriod() throws Exception {
        Cookie session = register("Carol", "carol@example.com", "secret123");
        long categoryId = createCategory(session, "Dining");
        createExpense(session, categoryId, "30.00");

        mockMvc.perform(post("/api/budgets")
                        .cookie(session)
                        .with(csrf())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"categoryId":%d,"limitAmount":120.00,"month":%d,"year":%d}
                                """.formatted(categoryId,
                                java.time.LocalDate.now().getMonthValue(),
                                java.time.LocalDate.now().getYear())))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.actualSpent").value(30.00))
                .andExpect(jsonPath("$.data.percentage").value(25.0));
    }

    @Test
    void savingsGoalProgressHandlesZeroScaleTargetAndCaps() throws Exception {
        Cookie session = register("Dave", "dave@example.com", "secret123");

        String goalJson = mockMvc.perform(post("/api/savings-goals")
                        .cookie(session)
                        .with(csrf())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"goalName":"Laptop","targetAmount":100.00,"deadline":"2999-01-01"}
                                """))
                .andExpect(status().isOk())
                .andReturn().getResponse().getContentAsString();
        long goalId = objectMapper.readTree(goalJson).path("data").path("id").asLong();

        mockMvc.perform(post("/api/savings-goals/" + goalId + "/add")
                        .cookie(session)
                        .with(csrf())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"amount":250.00}
                                """))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.progressPercentage").value(100.0))
                .andExpect(jsonPath("$.data.status").value("ACHIEVED"));

        mockMvc.perform(post("/api/savings-goals/" + goalId + "/add")
                        .cookie(session)
                        .with(csrf())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"amount":-1000.00}
                                """))
                .andExpect(status().isBadRequest());
    }

    private Cookie register(String name, String email, String password) throws Exception {
        Cookie cookie = mockMvc.perform(post("/api/auth/register")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"name":"%s","email":"%s","password":"%s"}
                                """.formatted(name, email, password)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.email").value(email))
                .andReturn().getResponse().getCookie("access_token");
        assertThat(cookie).isNotNull();
        return cookie;
    }

    private long createCategory(Cookie session, String name) throws Exception {
        String body = mockMvc.perform(post("/api/categories")
                        .cookie(session)
                        .with(csrf())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"name":"%s"}
                                """.formatted(name)))
                .andExpect(status().isOk())
                .andReturn().getResponse().getContentAsString();
        return objectMapper.readTree(body).path("data").path("id").asLong();
    }

    private long createExpense(Cookie session, long categoryId, String amount) throws Exception {
        String body = mockMvc.perform(post("/api/expenses")
                        .cookie(session)
                        .with(csrf())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"categoryId":%d,"amount":%s,"description":"test","date":"%s"}
                                """.formatted(categoryId, amount, java.time.LocalDate.now()))) 
                .andExpect(status().isOk())
                .andReturn().getResponse().getContentAsString();
        return objectMapper.readTree(body).path("data").path("id").asLong();
    }
}
