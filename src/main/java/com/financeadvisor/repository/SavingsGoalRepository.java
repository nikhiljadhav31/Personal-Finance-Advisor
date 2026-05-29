package com.financeadvisor.repository;

import com.financeadvisor.entity.SavingsGoal;
import com.financeadvisor.entity.User;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.List;

@Repository
public interface SavingsGoalRepository extends JpaRepository<SavingsGoal, Long> {
    List<SavingsGoal> findByUserOrderByDeadlineAsc(User user);
    java.util.Optional<SavingsGoal> findByIdAndUser(Long id, User user);
}
