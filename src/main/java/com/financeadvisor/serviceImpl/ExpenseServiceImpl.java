package com.financeadvisor.serviceImpl;

import com.financeadvisor.dto.request.ExpenseRequest;
import com.financeadvisor.dto.response.ExpenseResponse;
import com.financeadvisor.entity.Category;
import com.financeadvisor.entity.Expense;
import com.financeadvisor.entity.User;
import com.financeadvisor.exception.ResourceNotFoundException;
import com.financeadvisor.repository.CategoryRepository;
import com.financeadvisor.repository.ExpenseRepository;
import com.financeadvisor.service.ExpenseService;
import com.financeadvisor.util.CurrentUserProvider;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;

@Service
@Transactional
public class ExpenseServiceImpl implements ExpenseService {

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
        User user = currentUserProvider.require();
        Category category = requireCategory(request.getCategoryId(), user);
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
        User user = currentUserProvider.require();
        Expense expense = requireExpense(expenseId, user);
        expense.setCategory(requireCategory(request.getCategoryId(), user));
        expense.setAmount(request.getAmount());
        expense.setDescription(request.getDescription());
        expense.setDate(request.getDate());
        return map(expenseRepository.save(expense));
    }

    @Override
    public void deleteExpense(Long expenseId) {
        User user = currentUserProvider.require();
        expenseRepository.delete(requireExpense(expenseId, user));
    }

    @Override
    @Transactional(readOnly = true)
    public List<ExpenseResponse> getAllExpenses() {
        User user = currentUserProvider.require();
        return expenseRepository.findByUserOrderByDateDesc(user).stream()
                .map(this::map)
                .toList();
    }

    private Expense requireExpense(Long expenseId, User user) {
        return expenseRepository.findByIdAndUser(expenseId, user)
                .orElseThrow(() -> new ResourceNotFoundException("Expense not found"));
    }

    private Category requireCategory(Long categoryId, User user) {
        return categoryRepository.findByIdAndUser(categoryId, user)
                .orElseThrow(() -> new ResourceNotFoundException("Category not found"));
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
