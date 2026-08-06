package com.financeadvisor.controller;

import com.financeadvisor.dto.request.BudgetRequest;
import com.financeadvisor.dto.response.BudgetResponse;
import com.financeadvisor.exception.BadRequestException;
import com.financeadvisor.service.BudgetService;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MockMvc;

import java.math.BigDecimal;
import java.util.List;

import static com.financeadvisor.controller.ControllerTestSupport.json;
import static com.financeadvisor.controller.ControllerTestSupport.mockMvc;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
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
class BudgetControllerTest {

    @Mock
    private BudgetService budgetService;

    private MockMvc mvc;

    @BeforeEach
    void setUp() {
        mvc = mockMvc(new BudgetController(budgetService));
    }

    private BudgetRequest request() {
        BudgetRequest request = new BudgetRequest();
        request.setCategoryId(3L);
        request.setLimitAmount(new BigDecimal("200.00"));
        request.setMonth(2);
        request.setYear(2024);
        return request;
    }

    private BudgetResponse response() {
        return BudgetResponse.builder()
                .id(8L).categoryName("Food").limitAmount(new BigDecimal("200.00"))
                .actualSpent(new BigDecimal("150.00")).percentage(75.0).month(2).year(2024)
                .build();
    }

    @Test
    void createBudgetReturnsBudgetWithSpendSummary() throws Exception {
        when(budgetService.createBudget(any(BudgetRequest.class))).thenReturn(response());

        mvc.perform(post("/api/budgets").contentType(MediaType.APPLICATION_JSON).content(json(request())))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.message").value("Budget created"))
                .andExpect(jsonPath("$.data.actualSpent").value(150.00))
                .andExpect(jsonPath("$.data.percentage").value(75.0));
    }

    @Test
    void createBudgetRejectsMissingMonth() throws Exception {
        BudgetRequest request = request();
        request.setMonth(null);

        mvc.perform(post("/api/budgets").contentType(MediaType.APPLICATION_JSON).content(json(request)))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.message").value("month: Month is required"));
        verify(budgetService, never()).createBudget(any());
    }

    @Test
    void createBudgetReportsDuplicateAsBadRequest() throws Exception {
        when(budgetService.createBudget(any(BudgetRequest.class)))
                .thenThrow(new BadRequestException("Budget already exists for this category/month/year"));

        mvc.perform(post("/api/budgets").contentType(MediaType.APPLICATION_JSON).content(json(request())))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.message").value("Budget already exists for this category/month/year"));
    }

    @Test
    void listBudgetsReturnsAllBudgets() throws Exception {
        when(budgetService.getAllBudgets()).thenReturn(List.of(response()));

        mvc.perform(get("/api/budgets"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.length()").value(1))
                .andExpect(jsonPath("$.data[0].categoryName").value("Food"));
    }

    @Test
    void updateBudgetPassesPathIdToService() throws Exception {
        when(budgetService.updateBudget(eq(8L), any(BudgetRequest.class))).thenReturn(response());

        mvc.perform(put("/api/budgets/8").contentType(MediaType.APPLICATION_JSON).content(json(request())))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.message").value("Budget updated"));
        verify(budgetService).updateBudget(eq(8L), any(BudgetRequest.class));
    }

    @Test
    void deleteBudgetReturnsSuccessMessage() throws Exception {
        mvc.perform(delete("/api/budgets/8"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.message").value("Budget deleted"));
        verify(budgetService).deleteBudget(8L);
    }
}
