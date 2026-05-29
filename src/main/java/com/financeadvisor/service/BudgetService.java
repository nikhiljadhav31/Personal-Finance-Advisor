package com.financeadvisor.service;

import com.financeadvisor.dto.request.BudgetRequest;
import com.financeadvisor.dto.response.BudgetResponse;

import java.util.List;

public interface BudgetService {
    BudgetResponse createBudget(BudgetRequest request);
    BudgetResponse updateBudget(Long budgetId, BudgetRequest request);
    void deleteBudget(Long budgetId);
    List<BudgetResponse> getAllBudgets();
}
