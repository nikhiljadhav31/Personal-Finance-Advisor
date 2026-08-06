package com.financeadvisor.serviceImpl;

import com.financeadvisor.TestAuthentication;
import com.financeadvisor.dto.request.BudgetRequest;
import com.financeadvisor.dto.response.BudgetResponse;
import com.financeadvisor.entity.Budget;
import com.financeadvisor.entity.Category;
import com.financeadvisor.entity.Expense;
import com.financeadvisor.entity.User;
import com.financeadvisor.exception.BadRequestException;
import com.financeadvisor.exception.ResourceNotFoundException;
import com.financeadvisor.repository.BudgetRepository;
import com.financeadvisor.repository.CategoryRepository;
import com.financeadvisor.repository.ExpenseRepository;
import com.financeadvisor.repository.UserRepository;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.List;
import java.util.Optional;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class BudgetServiceImplTest {

    @Mock
    private BudgetRepository budgetRepository;

    @Mock
    private CategoryRepository categoryRepository;

    @Mock
    private ExpenseRepository expenseRepository;

    @Mock
    private UserRepository userRepository;

    private BudgetServiceImpl service;
    private User user;
    private Category category;

    @BeforeEach
    void setUp() {
        service = new BudgetServiceImpl(budgetRepository, categoryRepository, expenseRepository, userRepository);
        user = TestAuthentication.user();
        category = Category.builder().id(3L).user(user).name("Food").build();
        TestAuthentication.authenticate(user.getEmail());
    }

    @AfterEach
    void tearDown() {
        TestAuthentication.clear();
    }

    private void currentUserExists() {
        when(userRepository.findByEmail(user.getEmail())).thenReturn(Optional.of(user));
    }

    private BudgetRequest request(String limit) {
        BudgetRequest request = new BudgetRequest();
        request.setCategoryId(3L);
        request.setLimitAmount(new BigDecimal(limit));
        request.setMonth(2);
        request.setYear(2024);
        return request;
    }

    private Budget budget(BigDecimal limit) {
        return Budget.builder().id(8L).user(user).category(category).limitAmount(limit).month(2).year(2024).build();
    }

    private void expensesInPeriod(String... amounts) {
        List<Expense> expenses = java.util.Arrays.stream(amounts)
                .map(amount -> Expense.builder()
                        .user(user).category(category)
                        .amount(amount == null ? null : new BigDecimal(amount))
                        .build())
                .toList();
        when(expenseRepository.findByUserAndCategoryIdAndDateBetween(
                user, 3L, LocalDate.of(2024, 2, 1), LocalDate.of(2024, 2, 29)))
                .thenReturn(expenses);
    }

    @Test
    void createBudgetComputesSpentAndPercentageForTheMonth() {
        currentUserExists();
        when(categoryRepository.findByIdAndUser(3L, user)).thenReturn(Optional.of(category));
        when(budgetRepository.existsByUserAndCategoryIdAndMonthAndYear(user, 3L, 2, 2024)).thenReturn(false);
        when(budgetRepository.save(any(Budget.class))).thenAnswer(invocation -> {
            Budget saved = invocation.getArgument(0);
            saved.setId(8L);
            return saved;
        });
        expensesInPeriod("100.00", "50.00");

        BudgetResponse response = service.createBudget(request("200.00"));

        assertThat(response.getId()).isEqualTo(8L);
        assertThat(response.getCategoryName()).isEqualTo("Food");
        assertThat(response.getActualSpent()).isEqualByComparingTo("150.00");
        assertThat(response.getPercentage()).isEqualTo(75.0);
        assertThat(response.getMonth()).isEqualTo(2);
        assertThat(response.getYear()).isEqualTo(2024);
    }

    @Test
    void createBudgetRejectsDuplicateForSameCategoryAndPeriod() {
        currentUserExists();
        when(categoryRepository.findByIdAndUser(3L, user)).thenReturn(Optional.of(category));
        when(budgetRepository.existsByUserAndCategoryIdAndMonthAndYear(user, 3L, 2, 2024)).thenReturn(true);

        assertThatThrownBy(() -> service.createBudget(request("200.00")))
                .isInstanceOf(BadRequestException.class)
                .hasMessage("Budget already exists for this category/month/year");
        verify(budgetRepository, never()).save(any());
    }

    @Test
    void createBudgetFailsWhenCategoryIsNotOwnedByUser() {
        currentUserExists();
        when(categoryRepository.findByIdAndUser(3L, user)).thenReturn(Optional.empty());

        assertThatThrownBy(() -> service.createBudget(request("200.00")))
                .isInstanceOf(ResourceNotFoundException.class)
                .hasMessage("Category not found");
    }

    @Test
    void budgetResponseTreatsNullExpenseAmountsAsZero() {
        currentUserExists();
        Budget existing = budget(new BigDecimal("100.00"));
        when(budgetRepository.findByUserOrderByYearDescMonthDesc(user)).thenReturn(List.of(existing));
        expensesInPeriod("40.00", null);

        List<BudgetResponse> responses = service.getAllBudgets();

        assertThat(responses).hasSize(1);
        assertThat(responses.get(0).getActualSpent()).isEqualByComparingTo("40.00");
        assertThat(responses.get(0).getPercentage()).isEqualTo(40.0);
    }

    @Test
    void budgetResponseReportsZeroPercentageWhenLimitIsZero() {
        currentUserExists();
        when(budgetRepository.findByUserOrderByYearDescMonthDesc(user))
                .thenReturn(List.of(budget(BigDecimal.ZERO)));
        expensesInPeriod("40.00");

        assertThat(service.getAllBudgets().get(0).getPercentage()).isEqualTo(0.0);
    }

    @Test
    void budgetResponseReportsZeroPercentageWhenLimitIsNull() {
        currentUserExists();
        when(budgetRepository.findByUserOrderByYearDescMonthDesc(user))
                .thenReturn(List.of(budget(null)));
        expensesInPeriod("40.00");

        assertThat(service.getAllBudgets().get(0).getPercentage()).isEqualTo(0.0);
    }

    @Test
    void budgetResponseCapsPercentageAtUpperBound() {
        currentUserExists();
        when(budgetRepository.findByUserOrderByYearDescMonthDesc(user))
                .thenReturn(List.of(budget(new BigDecimal("1.00"))));
        expensesInPeriod("5000.00");

        assertThat(service.getAllBudgets().get(0).getPercentage()).isEqualTo(999.99);
    }

    @Test
    void updateBudgetReplacesCategoryLimitAndPeriod() {
        currentUserExists();
        Budget existing = Budget.builder().id(8L).user(user)
                .category(Category.builder().id(1L).name("Old").build())
                .limitAmount(new BigDecimal("10.00")).month(1).year(2023).build();
        when(budgetRepository.findByIdAndUser(8L, user)).thenReturn(Optional.of(existing));
        when(categoryRepository.findByIdAndUser(3L, user)).thenReturn(Optional.of(category));
        when(budgetRepository.save(existing)).thenReturn(existing);
        expensesInPeriod("20.00");

        BudgetResponse response = service.updateBudget(8L, request("200.00"));

        assertThat(existing.getCategory()).isSameAs(category);
        assertThat(existing.getLimitAmount()).isEqualByComparingTo("200.00");
        assertThat(existing.getMonth()).isEqualTo(2);
        assertThat(existing.getYear()).isEqualTo(2024);
        assertThat(response.getActualSpent()).isEqualByComparingTo("20.00");
    }

    @Test
    void updateBudgetFailsWhenBudgetIsMissing() {
        currentUserExists();
        when(budgetRepository.findByIdAndUser(8L, user)).thenReturn(Optional.empty());

        assertThatThrownBy(() -> service.updateBudget(8L, request("200.00")))
                .isInstanceOf(ResourceNotFoundException.class)
                .hasMessage("Budget not found");
    }

    @Test
    void deleteBudgetRemovesOwnedBudget() {
        currentUserExists();
        Budget existing = budget(new BigDecimal("100.00"));
        when(budgetRepository.findByIdAndUser(8L, user)).thenReturn(Optional.of(existing));

        service.deleteBudget(8L);

        verify(budgetRepository).delete(existing);
    }

    @Test
    void deleteBudgetFailsWhenBudgetIsMissing() {
        currentUserExists();
        when(budgetRepository.findByIdAndUser(8L, user)).thenReturn(Optional.empty());

        assertThatThrownBy(() -> service.deleteBudget(8L))
                .isInstanceOf(ResourceNotFoundException.class);
        verify(budgetRepository, never()).delete(any());
    }
}
