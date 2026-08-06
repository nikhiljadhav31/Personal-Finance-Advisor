package com.financeadvisor.serviceImpl;

import com.financeadvisor.dto.request.BudgetRequest;
import com.financeadvisor.dto.response.BudgetResponse;
import com.financeadvisor.entity.Budget;
import com.financeadvisor.entity.Category;
import com.financeadvisor.entity.User;
import com.financeadvisor.exception.BadRequestException;
import com.financeadvisor.repository.BudgetRepository;
import com.financeadvisor.repository.CategoryRepository;
import com.financeadvisor.repository.ExpenseRepository;
import com.financeadvisor.service.BudgetService;
import com.financeadvisor.util.CurrentUserProvider;
import com.financeadvisor.util.EntityLookup;
import com.financeadvisor.util.PercentageCalculator;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.List;
import java.util.stream.Collectors;

@Service
@Transactional
public class BudgetServiceImpl implements BudgetService {

    private static final String NOT_FOUND_MESSAGE = "Budget not found";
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
        User user = currentUserProvider.getCurrentUser();
        Category category = findCategory(request.getCategoryId(), user);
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
        User user = currentUserProvider.getCurrentUser();
        Budget budget = EntityLookup.require(budgetRepository.findByIdAndUser(budgetId, user), NOT_FOUND_MESSAGE);
        budget.setCategory(findCategory(request.getCategoryId(), user));
        budget.setLimitAmount(request.getLimitAmount());
        budget.setMonth(request.getMonth());
        budget.setYear(request.getYear());
        return buildBudgetResponse(budgetRepository.save(budget));
    }

    @Override
    public void deleteBudget(Long budgetId) {
        User user = currentUserProvider.getCurrentUser();
        Budget budget = EntityLookup.require(budgetRepository.findByIdAndUser(budgetId, user), NOT_FOUND_MESSAGE);
        budgetRepository.delete(budget);
    }

    @Override
    public List<BudgetResponse> getAllBudgets() {
        User user = currentUserProvider.getCurrentUser();
        return budgetRepository.findByUserOrderByYearDescMonthDesc(user).stream()
                .map(this::buildBudgetResponse)
                .collect(Collectors.toList());
    }

    private Category findCategory(Long categoryId, User user) {
        return EntityLookup.require(categoryRepository.findByIdAndUser(categoryId, user), "Category not found");
    }

    private BudgetResponse buildBudgetResponse(Budget budget) {
        LocalDate periodStart = LocalDate.of(budget.getYear(), budget.getMonth(), 1);
        LocalDate periodEnd = periodStart.withDayOfMonth(periodStart.lengthOfMonth());
        BigDecimal spent = expenseRepository.findByUserAndCategoryIdAndDateBetween(
                        budget.getUser(), budget.getCategory().getId(), periodStart, periodEnd)
                .stream()
                .map(expense -> expense.getAmount() == null ? BigDecimal.ZERO : expense.getAmount())
                .reduce(BigDecimal.ZERO, BigDecimal::add);

        double percentage = PercentageCalculator.percentageOf(spent, budget.getLimitAmount());

        return BudgetResponse.builder()
                .id(budget.getId())
                .categoryName(budget.getCategory().getName())
                .limitAmount(budget.getLimitAmount())
                .actualSpent(spent)
                .percentage(Math.min(percentage, MAX_PERCENTAGE))
                .month(budget.getMonth())
                .year(budget.getYear())
                .build();
    }
}
