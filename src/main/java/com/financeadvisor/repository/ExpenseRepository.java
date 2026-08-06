package com.financeadvisor.repository;

import com.financeadvisor.entity.Category;
import com.financeadvisor.entity.Expense;
import com.financeadvisor.entity.User;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.List;
import java.util.Optional;

@Repository
public interface ExpenseRepository extends JpaRepository<Expense, Long> {
    List<Expense> findByUserOrderByDateDesc(User user);
    List<Expense> findByUserAndDateBetween(User user, LocalDate from, LocalDate to);
    Optional<Expense> findByIdAndUser(Long id, User user);
    boolean existsByCategory(Category category);

    /**
     * Totals spend per category for a user over a date range, so budget listing does not
     * issue one query per budget.
     */
    @Query("""
            select e.category.id, coalesce(sum(e.amount), 0)
            from Expense e
            where e.user = :user and e.date between :from and :to
            group by e.category.id
            """)
    List<Object[]> sumAmountByCategory(@Param("user") User user,
                                       @Param("from") LocalDate from,
                                       @Param("to") LocalDate to);

    @Query("""
            select coalesce(sum(e.amount), 0)
            from Expense e
            where e.user = :user and e.category.id = :categoryId and e.date between :from and :to
            """)
    BigDecimal sumAmountByCategoryId(@Param("user") User user,
                                     @Param("categoryId") Long categoryId,
                                     @Param("from") LocalDate from,
                                     @Param("to") LocalDate to);
}
