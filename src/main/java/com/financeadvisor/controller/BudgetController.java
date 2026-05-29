package com.financeadvisor.controller;

import com.financeadvisor.dto.request.BudgetRequest;
import com.financeadvisor.dto.response.ApiResponse;
import com.financeadvisor.dto.response.BudgetResponse;
import com.financeadvisor.service.BudgetService;
import jakarta.validation.Valid;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/api/budgets")
public class BudgetController {

    private final BudgetService budgetService;

    public BudgetController(BudgetService budgetService) {
        this.budgetService = budgetService;
    }

    @PostMapping
    public ResponseEntity<ApiResponse<BudgetResponse>> createBudget(@Valid @RequestBody BudgetRequest request) {
        return ResponseEntity.ok(ApiResponse.success(budgetService.createBudget(request), "Budget created"));
    }

    @GetMapping
    public ResponseEntity<ApiResponse<List<BudgetResponse>>> listBudgets() {
        return ResponseEntity.ok(ApiResponse.success(budgetService.getAllBudgets()));
    }

    @PutMapping("/{id}")
    public ResponseEntity<ApiResponse<BudgetResponse>> updateBudget(@PathVariable("id") Long id,
                                                                    @Valid @RequestBody BudgetRequest request) {
        return ResponseEntity.ok(ApiResponse.success(budgetService.updateBudget(id, request), "Budget updated"));
    }

    @DeleteMapping("/{id}")
    public ResponseEntity<ApiResponse<Void>> deleteBudget(@PathVariable("id") Long id) {
        budgetService.deleteBudget(id);
        return ResponseEntity.ok(ApiResponse.success(null, "Budget deleted"));
    }
}
