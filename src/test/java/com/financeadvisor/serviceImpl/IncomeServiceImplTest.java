package com.financeadvisor.serviceImpl;

import com.financeadvisor.TestAuthentication;
import com.financeadvisor.dto.request.IncomeRequest;
import com.financeadvisor.dto.response.IncomeResponse;
import com.financeadvisor.entity.Income;
import com.financeadvisor.entity.User;
import com.financeadvisor.exception.ResourceNotFoundException;
import com.financeadvisor.repository.IncomeRepository;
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
class IncomeServiceImplTest {

    @Mock
    private IncomeRepository incomeRepository;

    @Mock
    private UserRepository userRepository;

    private IncomeServiceImpl service;
    private User user;

    @BeforeEach
    void setUp() {
        service = new IncomeServiceImpl(incomeRepository, userRepository);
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

    private IncomeRequest request() {
        IncomeRequest request = new IncomeRequest();
        request.setAmount(new BigDecimal("1200.00"));
        request.setSource("Salary");
        request.setDescription("April salary");
        request.setDate(LocalDate.of(2024, 4, 30));
        return request;
    }

    @Test
    void createIncomeSavesIncomeForCurrentUser() {
        currentUserExists();
        when(incomeRepository.save(any(Income.class))).thenAnswer(invocation -> {
            Income saved = invocation.getArgument(0);
            saved.setId(11L);
            return saved;
        });

        IncomeResponse response = service.createIncome(request());

        ArgumentCaptor<Income> captor = ArgumentCaptor.forClass(Income.class);
        verify(incomeRepository).save(captor.capture());
        assertThat(captor.getValue().getUser()).isSameAs(user);
        assertThat(response.getId()).isEqualTo(11L);
        assertThat(response.getSource()).isEqualTo("Salary");
        assertThat(response.getAmount()).isEqualByComparingTo("1200.00");
        assertThat(response.getDate()).isEqualTo(LocalDate.of(2024, 4, 30));
    }

    @Test
    void createIncomeFailsWhenAuthenticatedUserIsUnknown() {
        when(userRepository.findByEmail(user.getEmail())).thenReturn(Optional.empty());

        assertThatThrownBy(() -> service.createIncome(request()))
                .isInstanceOf(ResourceNotFoundException.class)
                .hasMessage("Authenticated user not found");
    }

    @Test
    void updateIncomeUpdatesOwnedRecord() {
        currentUserExists();
        Income existing = Income.builder().id(4L).user(user).amount(BigDecimal.ONE)
                .source("Old").description("Old").date(LocalDate.of(2023, 1, 1)).build();
        when(incomeRepository.findById(4L)).thenReturn(Optional.of(existing));
        when(incomeRepository.save(existing)).thenReturn(existing);

        IncomeResponse response = service.updateIncome(4L, request());

        assertThat(existing.getAmount()).isEqualByComparingTo("1200.00");
        assertThat(existing.getSource()).isEqualTo("Salary");
        assertThat(existing.getDescription()).isEqualTo("April salary");
        assertThat(existing.getDate()).isEqualTo(LocalDate.of(2024, 4, 30));
        assertThat(response.getId()).isEqualTo(4L);
    }

    @Test
    void updateIncomeFailsWhenRecordBelongsToAnotherUser() {
        currentUserExists();
        User other = TestAuthentication.user(99L, "other@example.com");
        when(incomeRepository.findById(4L)).thenReturn(Optional.of(Income.builder().id(4L).user(other).build()));

        assertThatThrownBy(() -> service.updateIncome(4L, request()))
                .isInstanceOf(ResourceNotFoundException.class)
                .hasMessage("Income record not found");
    }

    @Test
    void deleteIncomeRemovesOwnedRecord() {
        currentUserExists();
        Income existing = Income.builder().id(4L).user(user).build();
        when(incomeRepository.findById(4L)).thenReturn(Optional.of(existing));

        service.deleteIncome(4L);

        verify(incomeRepository).delete(existing);
    }

    @Test
    void deleteIncomeFailsWhenRecordIsMissing() {
        currentUserExists();
        when(incomeRepository.findById(4L)).thenReturn(Optional.empty());

        assertThatThrownBy(() -> service.deleteIncome(4L))
                .isInstanceOf(ResourceNotFoundException.class)
                .hasMessage("Income record not found");
        verify(incomeRepository, never()).delete(any());
    }

    @Test
    void getAllIncomesReturnsMappedRecords() {
        currentUserExists();
        when(incomeRepository.findByUserOrderByDateDesc(user)).thenReturn(List.of(
                Income.builder().id(1L).user(user).source("Salary").amount(new BigDecimal("100")).build(),
                Income.builder().id(2L).user(user).source("Bonus").amount(new BigDecimal("50")).build()));

        List<IncomeResponse> responses = service.getAllIncomes();

        assertThat(responses).extracting(IncomeResponse::getSource).containsExactly("Salary", "Bonus");
    }
}
