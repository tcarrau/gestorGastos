package com.tomas.backend.repository;

import com.tomas.backend.model.Expense;
import org.springframework.data.jpa.repository.JpaRepository;
import java.util.Optional;
import java.util.List;

public interface ExpenseRepository extends JpaRepository<Expense, Long> {
    List<Expense> findByGroupId(Long groupId);
    // Spring genera: SELECT * FROM expenses WHERE group_id = ?
}