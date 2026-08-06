package com.financeadvisor.serviceImpl;

import com.financeadvisor.dto.request.AddAmountRequest;
import com.financeadvisor.dto.request.SavingsGoalRequest;
import com.financeadvisor.dto.response.SavingsGoalResponse;
import com.financeadvisor.entity.SavingsGoal;
import com.financeadvisor.entity.User;
import com.financeadvisor.exception.ResourceNotFoundException;
import com.financeadvisor.exception.UnauthorizedException;
import com.financeadvisor.repository.SavingsGoalRepository;
import com.financeadvisor.repository.UserRepository;
import com.financeadvisor.service.SavingsGoalService;
import com.financeadvisor.util.SecurityUtil;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.List;
import java.util.stream.Collectors;

@Service
@Transactional
public class SavingsGoalServiceImpl implements SavingsGoalService {

    private final SavingsGoalRepository savingsGoalRepository;
    private final UserRepository userRepository;

    public SavingsGoalServiceImpl(SavingsGoalRepository savingsGoalRepository, UserRepository userRepository) {
        this.savingsGoalRepository = savingsGoalRepository;
        this.userRepository = userRepository;
    }

    @Override
    public SavingsGoalResponse createSavingsGoal(SavingsGoalRequest request) {
        User user = getCurrentUser();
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
        User user = getCurrentUser();
        SavingsGoal goal = savingsGoalRepository.findByIdAndUser(goalId, user)
                .orElseThrow(() -> new ResourceNotFoundException("Savings goal not found"));
        goal.setGoalName(request.getGoalName());
        goal.setTargetAmount(request.getTargetAmount());
        goal.setDeadline(request.getDeadline());
        refreshGoalStatus(goal);
        return map(savingsGoalRepository.save(goal));
    }

    @Override
    public void deleteSavingsGoal(Long goalId) {
        User user = getCurrentUser();
        SavingsGoal goal = savingsGoalRepository.findByIdAndUser(goalId, user)
                .orElseThrow(() -> new ResourceNotFoundException("Savings goal not found"));
        savingsGoalRepository.delete(goal);
    }

    @Override
    public List<SavingsGoalResponse> getAllSavingsGoals() {
        User user = getCurrentUser();
        return savingsGoalRepository.findByUserOrderByDeadlineAsc(user).stream()
                .peek(this::refreshGoalStatus)
                .map(this::map)
                .collect(Collectors.toList());
    }

    @Override
    public SavingsGoalResponse addAmount(Long goalId, AddAmountRequest request) {
        User user = getCurrentUser();
        SavingsGoal goal = savingsGoalRepository.findByIdAndUser(goalId, user)
                .orElseThrow(() -> new ResourceNotFoundException("Savings goal not found"));
        goal.setCurrentAmount(goal.getCurrentAmount().add(request.getAmount()));
        refreshGoalStatus(goal);
        return map(savingsGoalRepository.save(goal));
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
        BigDecimal target = goal.getTargetAmount();
        BigDecimal progress = target == null || target.compareTo(BigDecimal.ZERO) == 0
                ? BigDecimal.ZERO
                : goal.getCurrentAmount().divide(target, 4, java.math.RoundingMode.HALF_UP).multiply(BigDecimal.valueOf(100));

        return SavingsGoalResponse.builder()
                .id(goal.getId())
                .goalName(goal.getGoalName())
                .targetAmount(goal.getTargetAmount())
                .currentAmount(goal.getCurrentAmount())
                .progressPercentage(progress.doubleValue())
                .deadline(goal.getDeadline())
                .status(goal.getStatus().name())
                .build();
    }

    private User getCurrentUser() {
        String email = SecurityUtil.requireCurrentUserEmail();
        return userRepository.findByEmail(email)
                .orElseThrow(() -> new UnauthorizedException("Authenticated user no longer exists"));
    }
}
