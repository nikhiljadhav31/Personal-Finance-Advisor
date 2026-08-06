package com.financeadvisor.serviceImpl;

import com.financeadvisor.dto.request.ExpenseRequest;
import com.financeadvisor.dto.response.ExpenseResponse;
import com.financeadvisor.entity.Category;
import com.financeadvisor.entity.Expense;
import com.financeadvisor.entity.User;
import com.financeadvisor.exception.ResourceNotFoundException;
import com.financeadvisor.exception.UnauthorizedException;
import com.financeadvisor.repository.CategoryRepository;
import com.financeadvisor.repository.ExpenseRepository;
import com.financeadvisor.repository.UserRepository;
import com.financeadvisor.service.ExpenseService;
import com.financeadvisor.util.SecurityUtil;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;
import java.util.stream.Collectors;

@Service
@Transactional
public class ExpenseServiceImpl implements ExpenseService {

    private final ExpenseRepository expenseRepository;
    private final CategoryRepository categoryRepository;
    private final UserRepository userRepository;

    public ExpenseServiceImpl(ExpenseRepository expenseRepository,
                              CategoryRepository categoryRepository,
                              UserRepository userRepository) {
        this.expenseRepository = expenseRepository;
        this.categoryRepository = categoryRepository;
        this.userRepository = userRepository;
    }

    @Override
    public ExpenseResponse createExpense(ExpenseRequest request) {
        User user = getCurrentUser();
        Category category = categoryRepository.findByIdAndUser(request.getCategoryId(), user)
                .orElseThrow(() -> new ResourceNotFoundException("Category not found"));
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
        User user = getCurrentUser();
        Expense expense = expenseRepository.findById(expenseId)
                .filter(item -> item.getUser().getId().equals(user.getId()))
                .orElseThrow(() -> new ResourceNotFoundException("Expense not found"));
        Category category = categoryRepository.findByIdAndUser(request.getCategoryId(), user)
                .orElseThrow(() -> new ResourceNotFoundException("Category not found"));
        expense.setCategory(category);
        expense.setAmount(request.getAmount());
        expense.setDescription(request.getDescription());
        expense.setDate(request.getDate());
        return map(expenseRepository.save(expense));
    }

    @Override
    public void deleteExpense(Long expenseId) {
        User user = getCurrentUser();
        Expense expense = expenseRepository.findById(expenseId)
                .filter(item -> item.getUser().getId().equals(user.getId()))
                .orElseThrow(() -> new ResourceNotFoundException("Expense not found"));
        expenseRepository.delete(expense);
    }

    @Override
    public List<ExpenseResponse> getAllExpenses() {
        User user = getCurrentUser();
        return expenseRepository.findByUserOrderByDateDesc(user).stream()
                .map(this::map)
                .collect(Collectors.toList());
    }

    private User getCurrentUser() {
        String email = SecurityUtil.requireCurrentUserEmail();
        return userRepository.findByEmail(email)
                .orElseThrow(() -> new UnauthorizedException("Authenticated user no longer exists"));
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
