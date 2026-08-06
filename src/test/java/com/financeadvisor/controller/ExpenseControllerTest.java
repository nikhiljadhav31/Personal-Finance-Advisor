package com.financeadvisor.controller;

import com.financeadvisor.dto.request.ExpenseRequest;
import com.financeadvisor.dto.response.ExpenseResponse;
import com.financeadvisor.exception.ResourceNotFoundException;
import com.financeadvisor.service.ExpenseService;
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
class ExpenseControllerTest {

    @Mock
    private ExpenseService expenseService;

    private MockMvc mvc;

    @BeforeEach
    void setUp() {
        mvc = mockMvc(new ExpenseController(expenseService));
    }

    private ExpenseRequest request() {
        ExpenseRequest request = new ExpenseRequest();
        request.setAmount(new BigDecimal("25.50"));
        request.setCategoryId(3L);
        request.setDescription("Lunch");
        request.setDate(LocalDate.of(2024, 5, 1));
        return request;
    }

    private ExpenseResponse response() {
        return ExpenseResponse.builder()
                .id(1L).amount(new BigDecimal("25.50")).categoryName("Food")
                .description("Lunch").date(LocalDate.of(2024, 5, 1))
                .build();
    }

    @Test
    void createExpenseReturnsCreatedExpense() throws Exception {
        when(expenseService.createExpense(any(ExpenseRequest.class))).thenReturn(response());

        mvc.perform(post("/api/expenses").contentType(MediaType.APPLICATION_JSON).content(json(request())))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.categoryName").value("Food"))
                .andExpect(jsonPath("$.data.amount").value(25.50));
    }

    @Test
    void createExpenseRejectsNonPositiveAmount() throws Exception {
        ExpenseRequest request = request();
        request.setAmount(BigDecimal.ZERO);

        mvc.perform(post("/api/expenses").contentType(MediaType.APPLICATION_JSON).content(json(request)))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.message").value("amount: Amount must be greater than 0"));
        verify(expenseService, never()).createExpense(any());
    }

    @Test
    void createExpenseRejectsMissingCategory() throws Exception {
        ExpenseRequest request = request();
        request.setCategoryId(null);

        mvc.perform(post("/api/expenses").contentType(MediaType.APPLICATION_JSON).content(json(request)))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.message").value("categoryId: Category ID is required"));
    }

    @Test
    void listExpensesReturnsAllExpenses() throws Exception {
        when(expenseService.getAllExpenses()).thenReturn(List.of(response()));

        mvc.perform(get("/api/expenses"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.length()").value(1));
    }

    @Test
    void updateExpensePassesPathIdToService() throws Exception {
        when(expenseService.updateExpense(eq(9L), any(ExpenseRequest.class))).thenReturn(response());

        mvc.perform(put("/api/expenses/9").contentType(MediaType.APPLICATION_JSON).content(json(request())))
                .andExpect(status().isOk());
        verify(expenseService).updateExpense(eq(9L), any(ExpenseRequest.class));
    }

    @Test
    void updateExpenseReportsMissingExpenseAsNotFound() throws Exception {
        when(expenseService.updateExpense(eq(9L), any(ExpenseRequest.class)))
                .thenThrow(new ResourceNotFoundException("Expense not found"));

        mvc.perform(put("/api/expenses/9").contentType(MediaType.APPLICATION_JSON).content(json(request())))
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.message").value("Expense not found"));
    }

    @Test
    void deleteExpenseReturnsSuccessMessage() throws Exception {
        mvc.perform(delete("/api/expenses/9"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.success").value(true));
        verify(expenseService).deleteExpense(9L);
    }
}
