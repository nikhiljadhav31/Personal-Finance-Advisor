package com.financeadvisor.serviceImpl;

import com.financeadvisor.TestAuthentication;
import com.financeadvisor.dto.request.ExpenseRequest;
import com.financeadvisor.dto.response.ExpenseResponse;
import com.financeadvisor.entity.Category;
import com.financeadvisor.entity.Expense;
import com.financeadvisor.entity.User;
import com.financeadvisor.exception.ResourceNotFoundException;
import com.financeadvisor.repository.CategoryRepository;
import com.financeadvisor.repository.ExpenseRepository;
import com.financeadvisor.repository.UserRepository;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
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
class ExpenseServiceImplTest {

    @Mock
    private ExpenseRepository expenseRepository;

    @Mock
    private CategoryRepository categoryRepository;

    @Mock
    private UserRepository userRepository;

    private ExpenseServiceImpl service;
    private User user;
    private Category category;

    @BeforeEach
    void setUp() {
        service = new ExpenseServiceImpl(expenseRepository, categoryRepository, userRepository);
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

    private ExpenseRequest request() {
        ExpenseRequest request = new ExpenseRequest();
        request.setAmount(new BigDecimal("25.50"));
        request.setCategoryId(3L);
        request.setDescription("Lunch");
        request.setDate(LocalDate.of(2024, 5, 1));
        return request;
    }

    @Test
    void createExpenseSavesExpenseLinkedToUserAndCategory() {
        currentUserExists();
        when(categoryRepository.findByIdAndUser(3L, user)).thenReturn(Optional.of(category));
        when(expenseRepository.save(any(Expense.class))).thenAnswer(invocation -> {
            Expense saved = invocation.getArgument(0);
            saved.setId(42L);
            return saved;
        });

        ExpenseResponse response = service.createExpense(request());

        ArgumentCaptor<Expense> captor = ArgumentCaptor.forClass(Expense.class);
        verify(expenseRepository).save(captor.capture());
        assertThat(captor.getValue().getUser()).isSameAs(user);
        assertThat(captor.getValue().getCategory()).isSameAs(category);
        assertThat(response.getId()).isEqualTo(42L);
        assertThat(response.getAmount()).isEqualByComparingTo("25.50");
        assertThat(response.getCategoryName()).isEqualTo("Food");
        assertThat(response.getDescription()).isEqualTo("Lunch");
        assertThat(response.getDate()).isEqualTo(LocalDate.of(2024, 5, 1));
    }

    @Test
    void createExpenseFailsWhenCategoryIsNotOwnedByUser() {
        currentUserExists();
        when(categoryRepository.findByIdAndUser(3L, user)).thenReturn(Optional.empty());

        assertThatThrownBy(() -> service.createExpense(request()))
                .isInstanceOf(ResourceNotFoundException.class)
                .hasMessage("Category not found");
        verify(expenseRepository, never()).save(any());
    }

    @Test
    void updateExpenseUpdatesFieldsOfOwnedExpense() {
        currentUserExists();
        Expense existing = Expense.builder()
                .id(9L).user(user).category(Category.builder().id(1L).name("Old").build())
                .amount(BigDecimal.ONE).description("Old").date(LocalDate.of(2023, 1, 1))
                .build();
        when(expenseRepository.findById(9L)).thenReturn(Optional.of(existing));
        when(categoryRepository.findByIdAndUser(3L, user)).thenReturn(Optional.of(category));
        when(expenseRepository.save(existing)).thenReturn(existing);

        ExpenseResponse response = service.updateExpense(9L, request());

        assertThat(existing.getCategory()).isSameAs(category);
        assertThat(existing.getAmount()).isEqualByComparingTo("25.50");
        assertThat(existing.getDescription()).isEqualTo("Lunch");
        assertThat(existing.getDate()).isEqualTo(LocalDate.of(2024, 5, 1));
        assertThat(response.getCategoryName()).isEqualTo("Food");
    }

    @Test
    void updateExpenseFailsWhenExpenseBelongsToAnotherUser() {
        currentUserExists();
        User other = TestAuthentication.user(99L, "other@example.com");
        when(expenseRepository.findById(9L))
                .thenReturn(Optional.of(Expense.builder().id(9L).user(other).build()));

        assertThatThrownBy(() -> service.updateExpense(9L, request()))
                .isInstanceOf(ResourceNotFoundException.class)
                .hasMessage("Expense not found");
    }

    @Test
    void updateExpenseFailsWhenExpenseIsMissing() {
        currentUserExists();
        when(expenseRepository.findById(9L)).thenReturn(Optional.empty());

        assertThatThrownBy(() -> service.updateExpense(9L, request()))
                .isInstanceOf(ResourceNotFoundException.class)
                .hasMessage("Expense not found");
    }

    @Test
    void deleteExpenseRemovesOwnedExpense() {
        currentUserExists();
        Expense existing = Expense.builder().id(9L).user(user).category(category).build();
        when(expenseRepository.findById(9L)).thenReturn(Optional.of(existing));

        service.deleteExpense(9L);

        verify(expenseRepository).delete(existing);
    }

    @Test
    void deleteExpenseFailsWhenExpenseBelongsToAnotherUser() {
        currentUserExists();
        User other = TestAuthentication.user(99L, "other@example.com");
        when(expenseRepository.findById(9L))
                .thenReturn(Optional.of(Expense.builder().id(9L).user(other).build()));

        assertThatThrownBy(() -> service.deleteExpense(9L))
                .isInstanceOf(ResourceNotFoundException.class);
        verify(expenseRepository, never()).delete(any());
    }

    @Test
    void getAllExpensesReturnsMappedExpensesForUser() {
        currentUserExists();
        when(expenseRepository.findByUserOrderByDateDesc(user)).thenReturn(List.of(
                Expense.builder().id(1L).user(user).category(category).amount(new BigDecimal("5"))
                        .date(LocalDate.of(2024, 5, 2)).build(),
                Expense.builder().id(2L).user(user).category(category).amount(new BigDecimal("7"))
                        .date(LocalDate.of(2024, 5, 1)).build()));

        List<ExpenseResponse> responses = service.getAllExpenses();

        assertThat(responses).extracting(ExpenseResponse::getId).containsExactly(1L, 2L);
        assertThat(responses).allSatisfy(response -> assertThat(response.getCategoryName()).isEqualTo("Food"));
    }
}
