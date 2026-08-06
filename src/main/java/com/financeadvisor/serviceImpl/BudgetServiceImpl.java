package com.financeadvisor.serviceImpl;

import com.financeadvisor.dto.request.BudgetRequest;
import com.financeadvisor.dto.response.BudgetResponse;
import com.financeadvisor.entity.Budget;
import com.financeadvisor.entity.Category;
import com.financeadvisor.entity.User;
import com.financeadvisor.exception.BadRequestException;
import com.financeadvisor.exception.ResourceNotFoundException;
import com.financeadvisor.exception.UnauthorizedException;
import com.financeadvisor.repository.BudgetRepository;
import com.financeadvisor.repository.CategoryRepository;
import com.financeadvisor.repository.ExpenseRepository;
import com.financeadvisor.repository.UserRepository;
import com.financeadvisor.service.BudgetService;
import com.financeadvisor.util.SecurityUtil;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.LocalDate;
import java.util.List;
import java.util.stream.Collectors;

@Service
@Transactional
public class BudgetServiceImpl implements BudgetService {

    private final BudgetRepository budgetRepository;
    private final CategoryRepository categoryRepository;
    private final ExpenseRepository expenseRepository;
    private final UserRepository userRepository;

    public BudgetServiceImpl(BudgetRepository budgetRepository,
                             CategoryRepository categoryRepository,
                             ExpenseRepository expenseRepository,
                             UserRepository userRepository) {
        this.budgetRepository = budgetRepository;
        this.categoryRepository = categoryRepository;
        this.expenseRepository = expenseRepository;
        this.userRepository = userRepository;
    }

    @Override
    public BudgetResponse createBudget(BudgetRequest request) {
        User user = getCurrentUser();
        Category category = categoryRepository.findByIdAndUser(request.getCategoryId(), user)
                .orElseThrow(() -> new ResourceNotFoundException("Category not found"));
        if (budgetRepository.existsByUserAndCategoryIdAndMonthAndYear(user, category.getId(), request.getMonth(), request.getYear())) {
            throw new BadRequestException("Budget already exists for this category/month/year");
        }
        Budget budget = budgetRepository.save(Budget.builder()
                .user(user)
                .category(category)
                .limitAmount(request.getLimitAmount())
                .month(request.getMonth())
                .year(request.getYear())
                .build());
        return buildBudgetResponse(budget);
    }

    @Override
    public BudgetResponse updateBudget(Long budgetId, BudgetRequest request) {
        User user = getCurrentUser();
        Budget budget = budgetRepository.findByIdAndUser(budgetId, user)
                .orElseThrow(() -> new ResourceNotFoundException("Budget not found"));
        Category category = categoryRepository.findByIdAndUser(request.getCategoryId(), user)
                .orElseThrow(() -> new ResourceNotFoundException("Category not found"));
        budget.setCategory(category);
        budget.setLimitAmount(request.getLimitAmount());
        budget.setMonth(request.getMonth());
        budget.setYear(request.getYear());
        return buildBudgetResponse(budgetRepository.save(budget));
    }

    @Override
    public void deleteBudget(Long budgetId) {
        User user = getCurrentUser();
        Budget budget = budgetRepository.findByIdAndUser(budgetId, user)
                .orElseThrow(() -> new ResourceNotFoundException("Budget not found"));
        budgetRepository.delete(budget);
    }

    @Override
    public List<BudgetResponse> getAllBudgets() {
        User user = getCurrentUser();
        return budgetRepository.findByUserOrderByYearDescMonthDesc(user).stream()
                .map(this::buildBudgetResponse)
                .collect(Collectors.toList());
    }

    private BudgetResponse buildBudgetResponse(Budget budget) {
        LocalDate periodStart = LocalDate.of(budget.getYear(), budget.getMonth(), 1);
        LocalDate periodEnd = periodStart.withDayOfMonth(periodStart.lengthOfMonth());
        BigDecimal spent = expenseRepository.findByUserAndCategoryIdAndDateBetween(
                        budget.getUser(), budget.getCategory().getId(), periodStart, periodEnd)
                .stream()
                .map(expense -> expense.getAmount() == null ? BigDecimal.ZERO : expense.getAmount())
                .reduce(BigDecimal.ZERO, BigDecimal::add);

        double percentage = budget.getLimitAmount() == null || BigDecimal.ZERO.compareTo(budget.getLimitAmount()) == 0
                ? 0.0
                : spent.divide(budget.getLimitAmount(), 4, RoundingMode.HALF_UP).multiply(BigDecimal.valueOf(100)).doubleValue();

        return BudgetResponse.builder()
                .id(budget.getId())
                .categoryName(budget.getCategory().getName())
                .limitAmount(budget.getLimitAmount())
                .actualSpent(spent)
                .percentage(Math.min(percentage, 999.99))
                .month(budget.getMonth())
                .year(budget.getYear())
                .build();
    }

    private User getCurrentUser() {
        String email = SecurityUtil.requireCurrentUserEmail();
        return userRepository.findByEmail(email)
                .orElseThrow(() -> new UnauthorizedException("Authenticated user no longer exists"));
    }
}
