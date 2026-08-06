package com.financeadvisor.serviceImpl;

import com.financeadvisor.dto.request.IncomeRequest;
import com.financeadvisor.dto.response.IncomeResponse;
import com.financeadvisor.entity.Income;
import com.financeadvisor.entity.User;
import com.financeadvisor.repository.IncomeRepository;
import com.financeadvisor.service.IncomeService;
import com.financeadvisor.util.CurrentUserProvider;
import com.financeadvisor.util.EntityLookup;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;
import java.util.stream.Collectors;

@Service
@Transactional
public class IncomeServiceImpl implements IncomeService {

    private static final String NOT_FOUND_MESSAGE = "Income record not found";

    private final IncomeRepository incomeRepository;
    private final CurrentUserProvider currentUserProvider;

    public IncomeServiceImpl(IncomeRepository incomeRepository, CurrentUserProvider currentUserProvider) {
        this.incomeRepository = incomeRepository;
        this.currentUserProvider = currentUserProvider;
    }

    @Override
    public IncomeResponse createIncome(IncomeRequest request) {
        User user = currentUserProvider.getCurrentUser();
        Income income = incomeRepository.save(Income.builder()
                .user(user)
                .amount(request.getAmount())
                .source(request.getSource())
                .description(request.getDescription())
                .date(request.getDate())
                .build());
        return map(income);
    }

    @Override
    public IncomeResponse updateIncome(Long incomeId, IncomeRequest request) {
        User user = currentUserProvider.getCurrentUser();
        Income income = EntityLookup.requireOwnedBy(incomeRepository.findById(incomeId), user, NOT_FOUND_MESSAGE);
        income.setAmount(request.getAmount());
        income.setSource(request.getSource());
        income.setDescription(request.getDescription());
        income.setDate(request.getDate());
        return map(incomeRepository.save(income));
    }

    @Override
    public void deleteIncome(Long incomeId) {
        User user = currentUserProvider.getCurrentUser();
        Income income = EntityLookup.requireOwnedBy(incomeRepository.findById(incomeId), user, NOT_FOUND_MESSAGE);
        incomeRepository.delete(income);
    }

    @Override
    public List<IncomeResponse> getAllIncomes() {
        User user = currentUserProvider.getCurrentUser();
        return incomeRepository.findByUserOrderByDateDesc(user).stream()
                .map(this::map)
                .collect(Collectors.toList());
    }

    private IncomeResponse map(Income income) {
        return IncomeResponse.builder()
                .id(income.getId())
                .amount(income.getAmount())
                .source(income.getSource())
                .description(income.getDescription())
                .date(income.getDate())
                .build();
    }
}
