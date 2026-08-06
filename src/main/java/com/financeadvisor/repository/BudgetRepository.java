package com.financeadvisor.repository;

import com.financeadvisor.entity.Budget;
import com.financeadvisor.entity.Category;
import com.financeadvisor.entity.User;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.List;
import java.util.Optional;

@Repository
public interface BudgetRepository extends JpaRepository<Budget, Long> {
    List<Budget> findByUserOrderByYearDescMonthDesc(User user);
    Optional<Budget> findByIdAndUser(Long id, User user);
    boolean existsByUserAndCategoryIdAndMonthAndYear(User user, Long categoryId, Integer month, Integer year);
    boolean existsByUserAndCategoryIdAndMonthAndYearAndIdNot(User user, Long categoryId, Integer month, Integer year, Long id);
    boolean existsByCategory(Category category);
}
