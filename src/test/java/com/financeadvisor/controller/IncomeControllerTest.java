package com.financeadvisor.controller;

import com.financeadvisor.dto.request.IncomeRequest;
import com.financeadvisor.dto.response.IncomeResponse;
import com.financeadvisor.exception.ResourceNotFoundException;
import com.financeadvisor.service.IncomeService;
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
class IncomeControllerTest {

    @Mock
    private IncomeService incomeService;

    private MockMvc mvc;

    @BeforeEach
    void setUp() {
        mvc = mockMvc(new IncomeController(incomeService));
    }

    private IncomeRequest request() {
        IncomeRequest request = new IncomeRequest();
        request.setAmount(new BigDecimal("1200.00"));
        request.setSource("Salary");
        request.setDescription("April salary");
        request.setDate(LocalDate.of(2024, 4, 30));
        return request;
    }

    private IncomeResponse response() {
        return IncomeResponse.builder()
                .id(1L).amount(new BigDecimal("1200.00")).source("Salary")
                .description("April salary").date(LocalDate.of(2024, 4, 30))
                .build();
    }

    @Test
    void createIncomeReturnsCreatedIncome() throws Exception {
        when(incomeService.createIncome(any(IncomeRequest.class))).thenReturn(response());

        mvc.perform(post("/api/incomes").contentType(MediaType.APPLICATION_JSON).content(json(request())))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.source").value("Salary"));
    }

    @Test
    void createIncomeRejectsBlankSource() throws Exception {
        IncomeRequest request = request();
        request.setSource("");

        mvc.perform(post("/api/incomes").contentType(MediaType.APPLICATION_JSON).content(json(request)))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.message").value("source: Source is required"));
        verify(incomeService, never()).createIncome(any());
    }

    @Test
    void createIncomeRejectsMissingDate() throws Exception {
        IncomeRequest request = request();
        request.setDate(null);

        mvc.perform(post("/api/incomes").contentType(MediaType.APPLICATION_JSON).content(json(request)))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.message").value("date: Date is required"));
    }

    @Test
    void listIncomesReturnsAllIncomes() throws Exception {
        when(incomeService.getAllIncomes()).thenReturn(List.of(response()));

        mvc.perform(get("/api/incomes"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.length()").value(1));
    }

    @Test
    void updateIncomePassesPathIdToService() throws Exception {
        when(incomeService.updateIncome(eq(4L), any(IncomeRequest.class))).thenReturn(response());

        mvc.perform(put("/api/incomes/4").contentType(MediaType.APPLICATION_JSON).content(json(request())))
                .andExpect(status().isOk());
        verify(incomeService).updateIncome(eq(4L), any(IncomeRequest.class));
    }

    @Test
    void deleteIncomeReportsMissingRecordAsNotFound() throws Exception {
        doThrow(new ResourceNotFoundException("Income record not found")).when(incomeService).deleteIncome(4L);

        mvc.perform(delete("/api/incomes/4"))
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.message").value("Income record not found"));
    }

    @Test
    void deleteIncomeReturnsSuccessMessage() throws Exception {
        mvc.perform(delete("/api/incomes/4"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.success").value(true));
        verify(incomeService).deleteIncome(4L);
    }
}
