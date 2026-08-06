package com.financeadvisor.serviceImpl;

import com.financeadvisor.dto.request.ExpenseRequest;
import com.financeadvisor.dto.response.ExpenseResponse;
import com.financeadvisor.entity.Category;
import com.financeadvisor.entity.Expense;
import com.financeadvisor.entity.User;
import com.financeadvisor.repository.CategoryRepository;
import com.financeadvisor.repository.ExpenseRepository;
import com.financeadvisor.service.ExpenseService;
import com.financeadvisor.util.CurrentUserProvider;
import com.financeadvisor.util.EntityLookup;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;
import java.util.stream.Collectors;

@Service
@Transactional
public class ExpenseServiceImpl implements ExpenseService {

    private static final String NOT_FOUND_MESSAGE = "Expense not found";

    private final ExpenseRepository expenseRepository;
    private final CategoryRepository categoryRepository;
    private final CurrentUserProvider currentUserProvider;

    public ExpenseServiceImpl(ExpenseRepository expenseRepository,
                              CategoryRepository categoryRepository,
                              CurrentUserProvider currentUserProvider) {
        this.expenseRepository = expenseRepository;
        this.categoryRepository = categoryRepository;
        this.currentUserProvider = currentUserProvider;
    }

    @Override
    public ExpenseResponse createExpense(ExpenseRequest request) {
        User user = currentUserProvider.getCurrentUser();
        Category category = findCategory(request.getCategoryId(), user);
        Expense expense = expenseRepository.save(Expense.builder()
                .user(user)
                .category(category)
                .amount(request.getAmount())
                .description(request.getDescription())
                .date(request.getDate())
                .build());
        return map(expense);
    }

    @Override
    public ExpenseResponse updateExpense(Long expenseId, ExpenseRequest request) {
        User user = currentUserProvider.getCurrentUser();
        Expense expense = EntityLookup.requireOwnedBy(expenseRepository.findById(expenseId), user, NOT_FOUND_MESSAGE);
        expense.setCategory(findCategory(request.getCategoryId(), user));
        expense.setAmount(request.getAmount());
        expense.setDescription(request.getDescription());
        expense.setDate(request.getDate());
        return map(expenseRepository.save(expense));
    }

    @Override
    public void deleteExpense(Long expenseId) {
        User user = currentUserProvider.getCurrentUser();
        Expense expense = EntityLookup.requireOwnedBy(expenseRepository.findById(expenseId), user, NOT_FOUND_MESSAGE);
        expenseRepository.delete(expense);
    }

    @Override
    public List<ExpenseResponse> getAllExpenses() {
        User user = currentUserProvider.getCurrentUser();
        return expenseRepository.findByUserOrderByDateDesc(user).stream()
                .map(this::map)
                .collect(Collectors.toList());
    }

    private Category findCategory(Long categoryId, User user) {
        return EntityLookup.require(categoryRepository.findByIdAndUser(categoryId, user), "Category not found");
    }

    private ExpenseResponse map(Expense expense) {
        return ExpenseResponse.builder()
                .id(expense.getId())
                .amount(expense.getAmount())
                .categoryName(expense.getCategory().getName())
                .description(expense.getDescription())
                .date(expense.getDate())
                .build();
    }
}
