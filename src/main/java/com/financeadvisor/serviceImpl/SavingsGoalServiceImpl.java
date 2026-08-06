package com.financeadvisor.serviceImpl;

import com.financeadvisor.dto.request.AddAmountRequest;
import com.financeadvisor.dto.request.SavingsGoalRequest;
import com.financeadvisor.dto.response.SavingsGoalResponse;
import com.financeadvisor.entity.SavingsGoal;
import com.financeadvisor.entity.User;
import com.financeadvisor.exception.BadRequestException;
import com.financeadvisor.exception.ResourceNotFoundException;
import com.financeadvisor.repository.SavingsGoalRepository;
import com.financeadvisor.service.SavingsGoalService;
import com.financeadvisor.util.CurrentUserProvider;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.LocalDate;
import java.util.List;

@Service
@Transactional
public class SavingsGoalServiceImpl implements SavingsGoalService {

    private static final BigDecimal MAX_PROGRESS = BigDecimal.valueOf(100);

    private final SavingsGoalRepository savingsGoalRepository;
    private final CurrentUserProvider currentUserProvider;

    public SavingsGoalServiceImpl(SavingsGoalRepository savingsGoalRepository,
                                  CurrentUserProvider currentUserProvider) {
        this.savingsGoalRepository = savingsGoalRepository;
        this.currentUserProvider = currentUserProvider;
    }

    @Override
    public SavingsGoalResponse createSavingsGoal(SavingsGoalRequest request) {
        User user = currentUserProvider.require();
        SavingsGoal goal = SavingsGoal.builder()
                .user(user)
                .goalName(request.getGoalName())
                .targetAmount(request.getTargetAmount())
                .currentAmount(BigDecimal.ZERO)
                .deadline(request.getDeadline())
                .status(SavingsGoal.GoalStatus.IN_PROGRESS)
                .build();
        goal.setStatus(statusOf(goal));
        return map(savingsGoalRepository.save(goal));
    }

    @Override
    public SavingsGoalResponse updateSavingsGoal(Long goalId, SavingsGoalRequest request) {
        SavingsGoal goal = requireGoal(goalId);
        goal.setGoalName(request.getGoalName());
        goal.setTargetAmount(request.getTargetAmount());
        goal.setDeadline(request.getDeadline());
        goal.setStatus(statusOf(goal));
        return map(savingsGoalRepository.save(goal));
    }

    @Override
    public void deleteSavingsGoal(Long goalId) {
        savingsGoalRepository.delete(requireGoal(goalId));
    }

    @Override
    @Transactional(readOnly = true)
    public List<SavingsGoalResponse> getAllSavingsGoals() {
        User user = currentUserProvider.require();
        return savingsGoalRepository.findByUserOrderByDeadlineAsc(user).stream()
                .map(this::map)
                .toList();
    }

    @Override
    public SavingsGoalResponse addAmount(Long goalId, AddAmountRequest request) {
        if (request.getAmount().compareTo(BigDecimal.ZERO) == 0) {
            throw new BadRequestException("Amount must not be zero");
        }
        SavingsGoal goal = requireGoal(goalId);
        BigDecimal updated = goal.getCurrentAmount().add(request.getAmount());
        if (updated.compareTo(BigDecimal.ZERO) < 0) {
            throw new BadRequestException("Withdrawal exceeds the amount saved for this goal");
        }
        goal.setCurrentAmount(updated);
        goal.setStatus(statusOf(goal));
        return map(savingsGoalRepository.save(goal));
    }

    private SavingsGoal requireGoal(Long goalId) {
        User user = currentUserProvider.require();
        return savingsGoalRepository.findByIdAndUser(goalId, user)
                .orElseThrow(() -> new ResourceNotFoundException("Savings goal not found"));
    }

    /**
     * Derives the goal status without mutating persistent state on read paths.
     */
    private SavingsGoal.GoalStatus statusOf(SavingsGoal goal) {
        if (goal.getCurrentAmount().compareTo(goal.getTargetAmount()) >= 0) {
            return SavingsGoal.GoalStatus.ACHIEVED;
        }
        if (goal.getDeadline().isBefore(LocalDate.now())) {
            return SavingsGoal.GoalStatus.FAILED;
        }
        return SavingsGoal.GoalStatus.IN_PROGRESS;
    }

    private SavingsGoalResponse map(SavingsGoal goal) {
        BigDecimal target = goal.getTargetAmount();
        BigDecimal progress = target == null || target.compareTo(BigDecimal.ZERO) == 0
                ? BigDecimal.ZERO
                : goal.getCurrentAmount()
                        .divide(target, 4, RoundingMode.HALF_UP)
                        .multiply(BigDecimal.valueOf(100))
                        .min(MAX_PROGRESS);

        return SavingsGoalResponse.builder()
                .id(goal.getId())
                .goalName(goal.getGoalName())
                .targetAmount(target)
                .currentAmount(goal.getCurrentAmount())
                .progressPercentage(progress.doubleValue())
                .deadline(goal.getDeadline())
                .status(statusOf(goal).name())
                .build();
    }
}
