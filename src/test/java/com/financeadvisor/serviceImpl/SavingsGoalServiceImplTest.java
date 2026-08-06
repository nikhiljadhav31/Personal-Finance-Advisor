package com.financeadvisor.serviceImpl;

import com.financeadvisor.TestAuthentication;
import com.financeadvisor.dto.request.AddAmountRequest;
import com.financeadvisor.dto.request.SavingsGoalRequest;
import com.financeadvisor.dto.response.SavingsGoalResponse;
import com.financeadvisor.entity.SavingsGoal;
import com.financeadvisor.entity.User;
import com.financeadvisor.exception.ResourceNotFoundException;
import com.financeadvisor.repository.SavingsGoalRepository;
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
class SavingsGoalServiceImplTest {

    @Mock
    private SavingsGoalRepository savingsGoalRepository;

    @Mock
    private UserRepository userRepository;

    private SavingsGoalServiceImpl service;
    private User user;

    @BeforeEach
    void setUp() {
        service = new SavingsGoalServiceImpl(savingsGoalRepository, userRepository);
        user = TestAuthentication.user();
        TestAuthentication.authenticate(user.getEmail());
    }

    @AfterEach
    void tearDown() {
        TestAuthentication.clear();
    }

    private void currentUserExists() {
        when(userRepository.findByEmail(user.getEmail())).thenReturn(Optional.of(user));
    }

    private SavingsGoalRequest request(LocalDate deadline) {
        SavingsGoalRequest request = new SavingsGoalRequest();
        request.setGoalName("Car");
        request.setTargetAmount(new BigDecimal("1000"));
        request.setDeadline(deadline);
        return request;
    }

    private SavingsGoal goal(String current, String target, LocalDate deadline) {
        return SavingsGoal.builder()
                .id(6L).user(user).goalName("Car")
                .currentAmount(new BigDecimal(current))
                .targetAmount(new BigDecimal(target))
                .deadline(deadline)
                .status(SavingsGoal.GoalStatus.IN_PROGRESS)
                .build();
    }

    @Test
    void createSavingsGoalStartsAtZeroAndInProgress() {
        currentUserExists();
        when(savingsGoalRepository.save(any(SavingsGoal.class))).thenAnswer(invocation -> {
            SavingsGoal saved = invocation.getArgument(0);
            saved.setId(6L);
            return saved;
        });

        SavingsGoalResponse response = service.createSavingsGoal(request(LocalDate.now().plusMonths(1)));

        ArgumentCaptor<SavingsGoal> captor = ArgumentCaptor.forClass(SavingsGoal.class);
        verify(savingsGoalRepository).save(captor.capture());
        assertThat(captor.getValue().getUser()).isSameAs(user);
        assertThat(captor.getValue().getCurrentAmount()).isEqualByComparingTo("0");
        assertThat(response.getStatus()).isEqualTo("IN_PROGRESS");
        assertThat(response.getProgressPercentage()).isEqualTo(0.0);
    }

    @Test
    void createSavingsGoalFailsWhenAuthenticatedUserIsUnknown() {
        when(userRepository.findByEmail(user.getEmail())).thenReturn(Optional.empty());

        assertThatThrownBy(() -> service.createSavingsGoal(request(LocalDate.now().plusDays(1))))
                .isInstanceOf(ResourceNotFoundException.class)
                .hasMessage("Authenticated user not found");
    }

    @Test
    void updateSavingsGoalRefreshesFieldsAndProgress() {
        currentUserExists();
        SavingsGoal existing = goal("250", "500", LocalDate.now().plusDays(10));
        when(savingsGoalRepository.findByIdAndUser(6L, user)).thenReturn(Optional.of(existing));
        when(savingsGoalRepository.save(existing)).thenReturn(existing);

        SavingsGoalResponse response = service.updateSavingsGoal(6L, request(LocalDate.now().plusMonths(2)));

        assertThat(existing.getTargetAmount()).isEqualByComparingTo("1000");
        assertThat(existing.getStatus()).isEqualTo(SavingsGoal.GoalStatus.IN_PROGRESS);
        assertThat(response.getProgressPercentage()).isEqualTo(25.0);
    }

    @Test
    void updateSavingsGoalFailsWhenGoalIsMissing() {
        currentUserExists();
        when(savingsGoalRepository.findByIdAndUser(6L, user)).thenReturn(Optional.empty());

        assertThatThrownBy(() -> service.updateSavingsGoal(6L, request(LocalDate.now())))
                .isInstanceOf(ResourceNotFoundException.class)
                .hasMessage("Savings goal not found");
    }

    @Test
    void addAmountAccumulatesContributions() {
        currentUserExists();
        SavingsGoal existing = goal("100", "1000", LocalDate.now().plusDays(30));
        when(savingsGoalRepository.findByIdAndUser(6L, user)).thenReturn(Optional.of(existing));
        when(savingsGoalRepository.save(existing)).thenReturn(existing);
        AddAmountRequest request = new AddAmountRequest();
        request.setAmount(new BigDecimal("150"));

        SavingsGoalResponse response = service.addAmount(6L, request);

        assertThat(existing.getCurrentAmount()).isEqualByComparingTo("250");
        assertThat(response.getProgressPercentage()).isEqualTo(25.0);
        assertThat(response.getStatus()).isEqualTo("IN_PROGRESS");
    }

    @Test
    void addAmountMarksGoalAchievedWhenTargetIsReached() {
        currentUserExists();
        SavingsGoal existing = goal("900", "1000", LocalDate.now().plusDays(30));
        when(savingsGoalRepository.findByIdAndUser(6L, user)).thenReturn(Optional.of(existing));
        when(savingsGoalRepository.save(existing)).thenReturn(existing);
        AddAmountRequest request = new AddAmountRequest();
        request.setAmount(new BigDecimal("100"));

        SavingsGoalResponse response = service.addAmount(6L, request);

        assertThat(response.getStatus()).isEqualTo("ACHIEVED");
        assertThat(response.getProgressPercentage()).isEqualTo(100.0);
    }

    @Test
    void addAmountFailsWhenGoalIsMissing() {
        currentUserExists();
        when(savingsGoalRepository.findByIdAndUser(6L, user)).thenReturn(Optional.empty());
        AddAmountRequest request = new AddAmountRequest();
        request.setAmount(BigDecimal.TEN);

        assertThatThrownBy(() -> service.addAmount(6L, request))
                .isInstanceOf(ResourceNotFoundException.class)
                .hasMessage("Savings goal not found");
    }

    @Test
    void getAllSavingsGoalsMarksPastDeadlineGoalsAsFailed() {
        currentUserExists();
        SavingsGoal overdue = goal("10", "100", LocalDate.now().minusDays(1));
        SavingsGoal achieved = goal("100", "100", LocalDate.now().minusDays(1));
        SavingsGoal ongoing = goal("10", "100", LocalDate.now().plusDays(1));
        when(savingsGoalRepository.findByUserOrderByDeadlineAsc(user))
                .thenReturn(List.of(overdue, achieved, ongoing));

        List<SavingsGoalResponse> responses = service.getAllSavingsGoals();

        assertThat(responses).extracting(SavingsGoalResponse::getStatus)
                .containsExactly("FAILED", "ACHIEVED", "IN_PROGRESS");
        assertThat(overdue.getStatus()).isEqualTo(SavingsGoal.GoalStatus.FAILED);
    }

    @Test
    void progressIsZeroWhenTargetAmountIsZero() {
        currentUserExists();
        SavingsGoal existing = SavingsGoal.builder()
                .id(6L).user(user).goalName("Car")
                .currentAmount(BigDecimal.ZERO)
                .targetAmount(BigDecimal.ZERO)
                .deadline(LocalDate.now().plusDays(1))
                .status(SavingsGoal.GoalStatus.IN_PROGRESS)
                .build();
        when(savingsGoalRepository.findByUserOrderByDeadlineAsc(user)).thenReturn(List.of(existing));

        SavingsGoalResponse response = service.getAllSavingsGoals().get(0);

        assertThat(response.getProgressPercentage()).isEqualTo(0.0);
        assertThat(response.getStatus()).isEqualTo("ACHIEVED");
    }

    @Test
    void deleteSavingsGoalRemovesOwnedGoal() {
        currentUserExists();
        SavingsGoal existing = goal("10", "100", LocalDate.now().plusDays(1));
        when(savingsGoalRepository.findByIdAndUser(6L, user)).thenReturn(Optional.of(existing));

        service.deleteSavingsGoal(6L);

        verify(savingsGoalRepository).delete(existing);
    }

    @Test
    void deleteSavingsGoalFailsWhenGoalIsMissing() {
        currentUserExists();
        when(savingsGoalRepository.findByIdAndUser(6L, user)).thenReturn(Optional.empty());

        assertThatThrownBy(() -> service.deleteSavingsGoal(6L))
                .isInstanceOf(ResourceNotFoundException.class);
        verify(savingsGoalRepository, never()).delete(any());
    }
}
