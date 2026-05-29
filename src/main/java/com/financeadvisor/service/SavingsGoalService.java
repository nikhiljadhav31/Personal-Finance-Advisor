package com.financeadvisor.service;

import com.financeadvisor.dto.request.AddAmountRequest;
import com.financeadvisor.dto.request.SavingsGoalRequest;
import com.financeadvisor.dto.response.SavingsGoalResponse;

import java.util.List;

public interface SavingsGoalService {
    SavingsGoalResponse createSavingsGoal(SavingsGoalRequest request);
    SavingsGoalResponse updateSavingsGoal(Long goalId, SavingsGoalRequest request);
    void deleteSavingsGoal(Long goalId);
    List<SavingsGoalResponse> getAllSavingsGoals();
    SavingsGoalResponse addAmount(Long goalId, AddAmountRequest request);
}
