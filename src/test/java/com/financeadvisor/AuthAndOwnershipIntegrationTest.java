package com.financeadvisor;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.http.MediaType;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.web.servlet.MockMvc;

import static org.assertj.core.api.Assertions.assertThat;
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
    void registerReturnsTokenAndRejectsDuplicateEmail() throws Exception {
        String token = register("Alice", "alice@example.com", "secret123");
        assertThat(token).isNotBlank();

        mockMvc.perform(post("/api/auth/register")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"name":"Alice again","email":"alice@example.com","password":"secret123"}
                                """))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.success").value(false));
    }

    @Test
    void protectedEndpointsRequireAuthentication() throws Exception {
        mockMvc.perform(get("/api/expenses")).andExpect(status().isUnauthorized());
        mockMvc.perform(get("/api/expenses").header("Authorization", "Bearer not-a-jwt"))
                .andExpect(status().isUnauthorized());
    }

    @Test
    void usersCannotReadOrDeleteAnotherUsersExpense() throws Exception {
        String ownerToken = register("Owner", "owner@example.com", "secret123");
        String intruderToken = register("Intruder", "intruder@example.com", "secret123");

        long categoryId = createCategory(ownerToken, "Groceries");
        long expenseId = createExpense(ownerToken, categoryId, "25.00");

        mockMvc.perform(get("/api/expenses").header("Authorization", "Bearer " + intruderToken))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.length()").value(0));

        mockMvc.perform(delete("/api/expenses/" + expenseId)
                        .header("Authorization", "Bearer " + intruderToken))
                .andExpect(status().isNotFound());

        mockMvc.perform(get("/api/expenses").header("Authorization", "Bearer " + ownerToken))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.length()").value(1));
    }

    @Test
    void budgetRejectsOutOfRangeMonthWithBadRequest() throws Exception {
        String token = register("Bob", "bob@example.com", "secret123");
        long categoryId = createCategory(token, "Travel");

        mockMvc.perform(post("/api/budgets")
                        .header("Authorization", "Bearer " + token)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"categoryId":%d,"limitAmount":100.00,"month":13,"year":2026}
                                """.formatted(categoryId)))
                .andExpect(status().isBadRequest());
    }

    @Test
    void budgetReportsSpendAndPercentageForItsPeriod() throws Exception {
        String token = register("Carol", "carol@example.com", "secret123");
        long categoryId = createCategory(token, "Dining");
        createExpense(token, categoryId, "30.00");

        mockMvc.perform(post("/api/budgets")
                        .header("Authorization", "Bearer " + token)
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
        String token = register("Dave", "dave@example.com", "secret123");

        String goalJson = mockMvc.perform(post("/api/savings-goals")
                        .header("Authorization", "Bearer " + token)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"goalName":"Laptop","targetAmount":100.00,"deadline":"2999-01-01"}
                                """))
                .andExpect(status().isOk())
                .andReturn().getResponse().getContentAsString();
        long goalId = objectMapper.readTree(goalJson).path("data").path("id").asLong();

        mockMvc.perform(post("/api/savings-goals/" + goalId + "/add")
                        .header("Authorization", "Bearer " + token)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"amount":250.00}
                                """))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.progressPercentage").value(100.0))
                .andExpect(jsonPath("$.data.status").value("ACHIEVED"));

        mockMvc.perform(post("/api/savings-goals/" + goalId + "/add")
                        .header("Authorization", "Bearer " + token)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"amount":-1000.00}
                                """))
                .andExpect(status().isBadRequest());
    }

    private String register(String name, String email, String password) throws Exception {
        String body = mockMvc.perform(post("/api/auth/register")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"name":"%s","email":"%s","password":"%s"}
                                """.formatted(name, email, password)))
                .andExpect(status().isOk())
                .andReturn().getResponse().getContentAsString();
        JsonNode data = objectMapper.readTree(body).path("data");
        return data.path("token").asText();
    }

    private long createCategory(String token, String name) throws Exception {
        String body = mockMvc.perform(post("/api/categories")
                        .header("Authorization", "Bearer " + token)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"name":"%s"}
                                """.formatted(name)))
                .andExpect(status().isOk())
                .andReturn().getResponse().getContentAsString();
        return objectMapper.readTree(body).path("data").path("id").asLong();
    }

    private long createExpense(String token, long categoryId, String amount) throws Exception {
        String body = mockMvc.perform(post("/api/expenses")
                        .header("Authorization", "Bearer " + token)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"categoryId":%d,"amount":%s,"description":"test","date":"%s"}
                                """.formatted(categoryId, amount, java.time.LocalDate.now())))
                .andExpect(status().isOk())
                .andReturn().getResponse().getContentAsString();
        return objectMapper.readTree(body).path("data").path("id").asLong();
    }
}
