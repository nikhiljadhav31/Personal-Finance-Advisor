package com.financeadvisor.controller;

import com.financeadvisor.dto.request.AddAmountRequest;
import com.financeadvisor.dto.request.SavingsGoalRequest;
import com.financeadvisor.dto.response.ApiResponse;
import com.financeadvisor.dto.response.SavingsGoalResponse;
import com.financeadvisor.service.SavingsGoalService;
import jakarta.validation.Valid;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/api/savings-goals")
public class SavingsGoalController {

    private final SavingsGoalService savingsGoalService;

    public SavingsGoalController(SavingsGoalService savingsGoalService) {
        this.savingsGoalService = savingsGoalService;
    }

    @PostMapping
    public ResponseEntity<ApiResponse<SavingsGoalResponse>> createSavingsGoal(@Valid @RequestBody SavingsGoalRequest request) {
        return ResponseEntity.ok(ApiResponse.success(savingsGoalService.createSavingsGoal(request), "Savings goal created"));
    }

    @GetMapping
    public ResponseEntity<ApiResponse<List<SavingsGoalResponse>>> listSavingsGoals() {
        return ResponseEntity.ok(ApiResponse.success(savingsGoalService.getAllSavingsGoals()));
    }

    @PutMapping("/{id}")
    public ResponseEntity<ApiResponse<SavingsGoalResponse>> updateSavingsGoal(@PathVariable("id") Long id,
                                                                              @Valid @RequestBody SavingsGoalRequest request) {
        return ResponseEntity.ok(ApiResponse.success(savingsGoalService.updateSavingsGoal(id, request), "Savings goal updated"));
    }

    @PostMapping("/{id}/add")
    public ResponseEntity<ApiResponse<SavingsGoalResponse>> addAmount(@PathVariable("id") Long id,
                                                                       @Valid @RequestBody AddAmountRequest request) {
        return ResponseEntity.ok(ApiResponse.success(savingsGoalService.addAmount(id, request), "Amount added to savings goal"));
    }

    @DeleteMapping("/{id}")
    public ResponseEntity<ApiResponse<Void>> deleteSavingsGoal(@PathVariable("id") Long id) {
        savingsGoalService.deleteSavingsGoal(id);
        return ResponseEntity.ok(ApiResponse.success(null, "Savings goal deleted"));
    }
}
