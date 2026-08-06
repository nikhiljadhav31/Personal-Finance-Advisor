package com.financeadvisor.controller;

import com.financeadvisor.dto.request.AddAmountRequest;
import com.financeadvisor.dto.request.SavingsGoalRequest;
import com.financeadvisor.dto.response.SavingsGoalResponse;
import com.financeadvisor.exception.ResourceNotFoundException;
import com.financeadvisor.service.SavingsGoalService;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MockMvc;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.List;

import static com.financeadvisor.controller.ControllerTestSupport.json;
import static com.financeadvisor.controller.ControllerTestSupport.mockMvc;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.doThrow;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.delete;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@ExtendWith(MockitoExtension.class)
class SavingsGoalControllerTest {

    @Mock
    private SavingsGoalService savingsGoalService;

    private MockMvc mvc;

    @BeforeEach
    void setUp() {
        mvc = mockMvc(new SavingsGoalController(savingsGoalService));
    }

    private SavingsGoalRequest request() {
        SavingsGoalRequest request = new SavingsGoalRequest();
        request.setGoalName("Car");
        request.setTargetAmount(new BigDecimal("1000.00"));
        request.setDeadline(LocalDate.of(2025, 1, 1));
        return request;
    }

    private SavingsGoalResponse response() {
        return SavingsGoalResponse.builder()
                .id(6L).goalName("Car").targetAmount(new BigDecimal("1000.00"))
                .currentAmount(new BigDecimal("250.00")).progressPercentage(25.0)
                .deadline(LocalDate.of(2025, 1, 1)).status("IN_PROGRESS")
                .build();
    }

    @Test
    void createSavingsGoalReturnsGoalWithProgress() throws Exception {
        when(savingsGoalService.createSavingsGoal(any(SavingsGoalRequest.class))).thenReturn(response());

        mvc.perform(post("/api/savings-goals").contentType(MediaType.APPLICATION_JSON).content(json(request())))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.goalName").value("Car"))
                .andExpect(jsonPath("$.data.progressPercentage").value(25.0))
                .andExpect(jsonPath("$.data.status").value("IN_PROGRESS"));
    }

    @Test
    void createSavingsGoalRejectsMissingDeadline() throws Exception {
        SavingsGoalRequest request = request();
        request.setDeadline(null);

        mvc.perform(post("/api/savings-goals").contentType(MediaType.APPLICATION_JSON).content(json(request)))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.message").value("deadline: Deadline is required"));
        verify(savingsGoalService, never()).createSavingsGoal(any());
    }

    @Test
    void listSavingsGoalsReturnsAllGoals() throws Exception {
        when(savingsGoalService.getAllSavingsGoals()).thenReturn(List.of(response()));

        mvc.perform(get("/api/savings-goals"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.length()").value(1));
    }

    @Test
    void updateSavingsGoalPassesPathIdToService() throws Exception {
        when(savingsGoalService.updateSavingsGoal(eq(6L), any(SavingsGoalRequest.class))).thenReturn(response());

        mvc.perform(put("/api/savings-goals/6").contentType(MediaType.APPLICATION_JSON).content(json(request())))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.message").value("Savings goal updated"));
        verify(savingsGoalService).updateSavingsGoal(eq(6L), any(SavingsGoalRequest.class));
    }

    @Test
    void addAmountReturnsUpdatedGoal() throws Exception {
        AddAmountRequest request = new AddAmountRequest();
        request.setAmount(new BigDecimal("150.00"));
        when(savingsGoalService.addAmount(eq(6L), any(AddAmountRequest.class))).thenReturn(response());

        mvc.perform(post("/api/savings-goals/6/add").contentType(MediaType.APPLICATION_JSON).content(json(request)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.message").value("Amount added to savings goal"))
                .andExpect(jsonPath("$.data.currentAmount").value(250.00));
    }

    @Test
    void addAmountRejectsNonPositiveAmount() throws Exception {
        AddAmountRequest request = new AddAmountRequest();
        request.setAmount(BigDecimal.ZERO);

        mvc.perform(post("/api/savings-goals/6/add").contentType(MediaType.APPLICATION_JSON).content(json(request)))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.message").value("amount: Amount must be greater than 0"));
        verify(savingsGoalService, never()).addAmount(any(), any());
    }

    @Test
    void deleteSavingsGoalReportsMissingGoalAsNotFound() throws Exception {
        doThrow(new ResourceNotFoundException("Savings goal not found"))
                .when(savingsGoalService).deleteSavingsGoal(6L);

        mvc.perform(delete("/api/savings-goals/6"))
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.message").value("Savings goal not found"));
    }

    @Test
    void deleteSavingsGoalReturnsSuccessMessage() throws Exception {
        mvc.perform(delete("/api/savings-goals/6"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.success").value(true));
        verify(savingsGoalService).deleteSavingsGoal(6L);
    }
}
