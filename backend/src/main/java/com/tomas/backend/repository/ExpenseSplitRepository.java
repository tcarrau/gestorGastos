package com.tomas.backend.repository;

import com.tomas.backend.model.ExpenseSplit;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.List;

public interface ExpenseSplitRepository extends JpaRepository<ExpenseSplit, Long> {
    @Query("SELECT es FROM ExpenseSplit es JOIN FETCH es.user WHERE es.expense.id IN :expenseIds")
    List<ExpenseSplit> findByExpenseIdInWithUser(@Param("expenseIds") List<Long> expenseIds);

    @Query("""
        SELECT es FROM ExpenseSplit es
        JOIN FETCH es.expense e
        JOIN FETCH e.paidBy
        JOIN FETCH e.group
        WHERE es.user.id = :userId
          AND e.paidBy.id <> :userId
        ORDER BY e.createdAt DESC
        """)
    List<ExpenseSplit> findDebtsByUserId(@Param("userId") Long userId);
}
