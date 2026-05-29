package com.financeadvisor.controller;

import com.financeadvisor.dto.request.IncomeRequest;
import com.financeadvisor.dto.response.ApiResponse;
import com.financeadvisor.dto.response.IncomeResponse;
import com.financeadvisor.service.IncomeService;
import jakarta.validation.Valid;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/api/incomes")
public class IncomeController {

    private final IncomeService incomeService;

    public IncomeController(IncomeService incomeService) {
        this.incomeService = incomeService;
    }

    @PostMapping
    public ResponseEntity<ApiResponse<IncomeResponse>> createIncome(@Valid @RequestBody IncomeRequest request) {
        return ResponseEntity.ok(ApiResponse.success(incomeService.createIncome(request), "Income created"));
    }

    @GetMapping
    public ResponseEntity<ApiResponse<List<IncomeResponse>>> listIncomes() {
        return ResponseEntity.ok(ApiResponse.success(incomeService.getAllIncomes()));
    }

    @PutMapping("/{id}")
    public ResponseEntity<ApiResponse<IncomeResponse>> updateIncome(@PathVariable("id") Long id,
                                                                    @Valid @RequestBody IncomeRequest request) {
        return ResponseEntity.ok(ApiResponse.success(incomeService.updateIncome(id, request), "Income updated"));
    }

    @DeleteMapping("/{id}")
    public ResponseEntity<ApiResponse<Void>> deleteIncome(@PathVariable("id") Long id) {
        incomeService.deleteIncome(id);
        return ResponseEntity.ok(ApiResponse.success(null, "Income deleted"));
    }
}
