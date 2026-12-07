package com.tomas.backend.repository;

import com.tomas.backend.model.Expense;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.List;

public interface ExpenseRepository extends JpaRepository<Expense, Long> {
    List<Expense> findByGroupId(Long groupId);

    @Query("SELECT e FROM Expense e JOIN FETCH e.paidBy WHERE e.group.id = :groupId ORDER BY e.createdAt DESC")
    List<Expense> findByGroupIdWithPaidBy(@Param("groupId") Long groupId);
}
