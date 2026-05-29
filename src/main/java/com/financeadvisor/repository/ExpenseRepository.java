package com.financeadvisor.repository;

import com.financeadvisor.entity.Expense;
import com.financeadvisor.entity.User;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.time.LocalDate;
import java.util.List;

@Repository
public interface ExpenseRepository extends JpaRepository<Expense, Long> {
    List<Expense> findByUserOrderByDateDesc(User user);
    List<Expense> findByUserAndDateBetween(User user, LocalDate from, LocalDate to);
    List<Expense> findByUserAndCategoryIdAndDateBetween(User user, Long categoryId, LocalDate from, LocalDate to);
}
