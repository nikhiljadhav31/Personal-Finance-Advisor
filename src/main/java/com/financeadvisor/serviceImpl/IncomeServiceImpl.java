package com.financeadvisor.serviceImpl;

import com.financeadvisor.dto.request.IncomeRequest;
import com.financeadvisor.dto.response.IncomeResponse;
import com.financeadvisor.entity.Income;
import com.financeadvisor.entity.User;
import com.financeadvisor.exception.ResourceNotFoundException;
import com.financeadvisor.exception.UnauthorizedException;
import com.financeadvisor.repository.IncomeRepository;
import com.financeadvisor.repository.UserRepository;
import com.financeadvisor.service.IncomeService;
import com.financeadvisor.util.SecurityUtil;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;
import java.util.stream.Collectors;

@Service
@Transactional
public class IncomeServiceImpl implements IncomeService {

    private final IncomeRepository incomeRepository;
    private final UserRepository userRepository;

    public IncomeServiceImpl(IncomeRepository incomeRepository, UserRepository userRepository) {
        this.incomeRepository = incomeRepository;
        this.userRepository = userRepository;
    }

    @Override
    public IncomeResponse createIncome(IncomeRequest request) {
        User user = getCurrentUser();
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
        User user = getCurrentUser();
        Income income = incomeRepository.findById(incomeId)
                .filter(item -> item.getUser().getId().equals(user.getId()))
                .orElseThrow(() -> new ResourceNotFoundException("Income record not found"));
        income.setAmount(request.getAmount());
        income.setSource(request.getSource());
        income.setDescription(request.getDescription());
        income.setDate(request.getDate());
        return map(incomeRepository.save(income));
    }

    @Override
    public void deleteIncome(Long incomeId) {
        User user = getCurrentUser();
        Income income = incomeRepository.findById(incomeId)
                .filter(item -> item.getUser().getId().equals(user.getId()))
                .orElseThrow(() -> new ResourceNotFoundException("Income record not found"));
        incomeRepository.delete(income);
    }

    @Override
    public List<IncomeResponse> getAllIncomes() {
        User user = getCurrentUser();
        return incomeRepository.findByUserOrderByDateDesc(user).stream()
                .map(this::map)
                .collect(Collectors.toList());
    }

    private User getCurrentUser() {
        String email = SecurityUtil.requireCurrentUserEmail();
        return userRepository.findByEmail(email)
                .orElseThrow(() -> new UnauthorizedException("Authenticated user no longer exists"));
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
