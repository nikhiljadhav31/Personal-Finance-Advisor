package com.financeadvisor.serviceImpl;

import com.financeadvisor.dto.request.BudgetRequest;
import com.financeadvisor.dto.response.BudgetResponse;
import com.financeadvisor.entity.Budget;
import com.financeadvisor.entity.Category;
import com.financeadvisor.entity.User;
import com.financeadvisor.exception.BadRequestException;
import com.financeadvisor.exception.ResourceNotFoundException;
import com.financeadvisor.repository.BudgetRepository;
import com.financeadvisor.repository.CategoryRepository;
import com.financeadvisor.repository.ExpenseRepository;
import com.financeadvisor.service.BudgetService;
import com.financeadvisor.util.CurrentUserProvider;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.YearMonth;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

@Service
@Transactional
public class BudgetServiceImpl implements BudgetService {

    private static final double MAX_PERCENTAGE = 999.99;

    private final BudgetRepository budgetRepository;
    private final CategoryRepository categoryRepository;
    private final ExpenseRepository expenseRepository;
    private final CurrentUserProvider currentUserProvider;

    public BudgetServiceImpl(BudgetRepository budgetRepository,
                             CategoryRepository categoryRepository,
                             ExpenseRepository expenseRepository,
                             CurrentUserProvider currentUserProvider) {
        this.budgetRepository = budgetRepository;
        this.categoryRepository = categoryRepository;
        this.expenseRepository = expenseRepository;
        this.currentUserProvider = currentUserProvider;
    }

    @Override
    public BudgetResponse createBudget(BudgetRequest request) {
        User user = currentUserProvider.require();
        Category category = requireCategory(request.getCategoryId(), user);
        if (budgetRepository.existsByUserAndCategoryIdAndMonthAndYear(
                user, category.getId(), request.getMonth(), request.getYear())) {
            throw new BadRequestException("Budget already exists for this category/month/year");
        }
        Budget budget = budgetRepository.save(Budget.builder()
                .user(user)
                .category(category)
                .limitAmount(request.getLimitAmount())
                .month(request.getMonth())
                .year(request.getYear())
                .build());
        return buildBudgetResponse(budget, spentFor(budget));
    }

    @Override
    public BudgetResponse updateBudget(Long budgetId, BudgetRequest request) {
        User user = currentUserProvider.require();
        Budget budget = budgetRepository.findByIdAndUser(budgetId, user)
                .orElseThrow(() -> new ResourceNotFoundException("Budget not found"));
        Category category = requireCategory(request.getCategoryId(), user);
        if (budgetRepository.existsByUserAndCategoryIdAndMonthAndYearAndIdNot(
                user, category.getId(), request.getMonth(), request.getYear(), budgetId)) {
            throw new BadRequestException("Budget already exists for this category/month/year");
        }
        budget.setCategory(category);
        budget.setLimitAmount(request.getLimitAmount());
        budget.setMonth(request.getMonth());
        budget.setYear(request.getYear());
        Budget saved = budgetRepository.save(budget);
        return buildBudgetResponse(saved, spentFor(saved));
    }

    @Override
    public void deleteBudget(Long budgetId) {
        User user = currentUserProvider.require();
        Budget budget = budgetRepository.findByIdAndUser(budgetId, user)
                .orElseThrow(() -> new ResourceNotFoundException("Budget not found"));
        budgetRepository.delete(budget);
    }

    @Override
    @Transactional(readOnly = true)
    public List<BudgetResponse> getAllBudgets() {
        User user = currentUserProvider.require();
        List<Budget> budgets = budgetRepository.findByUserOrderByYearDescMonthDesc(user);
        Map<YearMonth, Map<Long, BigDecimal>> spentByPeriod = new HashMap<>();

        return budgets.stream()
                .map(budget -> {
                    YearMonth period = YearMonth.of(budget.getYear(), budget.getMonth());
                    Map<Long, BigDecimal> spentByCategory = spentByPeriod.computeIfAbsent(
                            period, key -> loadSpentByCategory(user, key));
                    BigDecimal spent = spentByCategory.getOrDefault(budget.getCategory().getId(), BigDecimal.ZERO);
                    return buildBudgetResponse(budget, spent);
                })
                .toList();
    }

    private Map<Long, BigDecimal> loadSpentByCategory(User user, YearMonth period) {
        Map<Long, BigDecimal> totals = new HashMap<>();
        for (Object[] row : expenseRepository.sumAmountByCategory(
                user, period.atDay(1), period.atEndOfMonth())) {
            totals.put((Long) row[0], (BigDecimal) row[1]);
        }
        return totals;
    }

    private BigDecimal spentFor(Budget budget) {
        YearMonth period = YearMonth.of(budget.getYear(), budget.getMonth());
        BigDecimal spent = expenseRepository.sumAmountByCategoryId(
                budget.getUser(), budget.getCategory().getId(), period.atDay(1), period.atEndOfMonth());
        return spent == null ? BigDecimal.ZERO : spent;
    }

    private BudgetResponse buildBudgetResponse(Budget budget, BigDecimal spent) {
        BigDecimal limit = budget.getLimitAmount();
        double percentage = limit == null || limit.compareTo(BigDecimal.ZERO) == 0
                ? 0.0
                : spent.divide(limit, 4, RoundingMode.HALF_UP)
                        .multiply(BigDecimal.valueOf(100))
                        .doubleValue();

        return BudgetResponse.builder()
                .id(budget.getId())
                .categoryName(budget.getCategory().getName())
                .limitAmount(limit)
                .actualSpent(spent)
                .percentage(Math.min(percentage, MAX_PERCENTAGE))
                .month(budget.getMonth())
                .year(budget.getYear())
                .build();
    }

    private Category requireCategory(Long categoryId, User user) {
        return categoryRepository.findByIdAndUser(categoryId, user)
                .orElseThrow(() -> new ResourceNotFoundException("Category not found"));
    }
}
