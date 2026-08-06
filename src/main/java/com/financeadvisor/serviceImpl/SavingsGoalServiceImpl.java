package com.financeadvisor.serviceImpl;

import com.financeadvisor.dto.request.AddAmountRequest;
import com.financeadvisor.dto.request.SavingsGoalRequest;
import com.financeadvisor.dto.response.SavingsGoalResponse;
import com.financeadvisor.entity.SavingsGoal;
import com.financeadvisor.entity.User;
import com.financeadvisor.repository.SavingsGoalRepository;
import com.financeadvisor.service.SavingsGoalService;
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
public class SavingsGoalServiceImpl implements SavingsGoalService {

    private static final String NOT_FOUND_MESSAGE = "Savings goal not found";

    private final SavingsGoalRepository savingsGoalRepository;
    private final CurrentUserProvider currentUserProvider;

    public SavingsGoalServiceImpl(SavingsGoalRepository savingsGoalRepository, CurrentUserProvider currentUserProvider) {
        this.savingsGoalRepository = savingsGoalRepository;
        this.currentUserProvider = currentUserProvider;
    }

    @Override
    public SavingsGoalResponse createSavingsGoal(SavingsGoalRequest request) {
        User user = currentUserProvider.getCurrentUser();
        SavingsGoal goal = SavingsGoal.builder()
                .user(user)
                .goalName(request.getGoalName())
                .targetAmount(request.getTargetAmount())
                .currentAmount(BigDecimal.ZERO)
                .deadline(request.getDeadline())
                .status(SavingsGoal.GoalStatus.IN_PROGRESS)
                .build();
        return map(savingsGoalRepository.save(goal));
    }

    @Override
    public SavingsGoalResponse updateSavingsGoal(Long goalId, SavingsGoalRequest request) {
        SavingsGoal goal = findGoal(goalId);
        goal.setGoalName(request.getGoalName());
        goal.setTargetAmount(request.getTargetAmount());
        goal.setDeadline(request.getDeadline());
        refreshGoalStatus(goal);
        return map(savingsGoalRepository.save(goal));
    }

    @Override
    public void deleteSavingsGoal(Long goalId) {
        savingsGoalRepository.delete(findGoal(goalId));
    }

    @Override
    public List<SavingsGoalResponse> getAllSavingsGoals() {
        User user = currentUserProvider.getCurrentUser();
        return savingsGoalRepository.findByUserOrderByDeadlineAsc(user).stream()
                .peek(this::refreshGoalStatus)
                .map(this::map)
                .collect(Collectors.toList());
    }

    @Override
    public SavingsGoalResponse addAmount(Long goalId, AddAmountRequest request) {
        SavingsGoal goal = findGoal(goalId);
        goal.setCurrentAmount(goal.getCurrentAmount().add(request.getAmount()));
        refreshGoalStatus(goal);
        return map(savingsGoalRepository.save(goal));
    }

    private SavingsGoal findGoal(Long goalId) {
        User user = currentUserProvider.getCurrentUser();
        return EntityLookup.require(savingsGoalRepository.findByIdAndUser(goalId, user), NOT_FOUND_MESSAGE);
    }

    private void refreshGoalStatus(SavingsGoal goal) {
        if (goal.getCurrentAmount().compareTo(goal.getTargetAmount()) >= 0) {
            goal.setStatus(SavingsGoal.GoalStatus.ACHIEVED);
            return;
        }
        if (goal.getDeadline().isBefore(LocalDate.now())) {
            goal.setStatus(SavingsGoal.GoalStatus.FAILED);
            return;
        }
        goal.setStatus(SavingsGoal.GoalStatus.IN_PROGRESS);
    }

    private SavingsGoalResponse map(SavingsGoal goal) {
        return SavingsGoalResponse.builder()
                .id(goal.getId())
                .goalName(goal.getGoalName())
                .targetAmount(goal.getTargetAmount())
                .currentAmount(goal.getCurrentAmount())
                .progressPercentage(PercentageCalculator.percentageOf(goal.getCurrentAmount(), goal.getTargetAmount()))
                .deadline(goal.getDeadline())
                .status(goal.getStatus().name())
                .build();
    }
}
