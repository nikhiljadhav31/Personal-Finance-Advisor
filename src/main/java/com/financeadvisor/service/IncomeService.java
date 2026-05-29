package com.financeadvisor.service;

import com.financeadvisor.dto.request.IncomeRequest;
import com.financeadvisor.dto.response.IncomeResponse;

import java.util.List;

public interface IncomeService {
    IncomeResponse createIncome(IncomeRequest request);
    IncomeResponse updateIncome(Long incomeId, IncomeRequest request);
    void deleteIncome(Long incomeId);
    List<IncomeResponse> getAllIncomes();
}
