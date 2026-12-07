package com.tomas.backend.repository;

import com.tomas.backend.model.ExpenseSplit;
import org.springframework.data.jpa.repository.JpaRepository;
import java.util.Optional;

public interface ExpenseSplitRepository extends JpaRepository<ExpenseSplit, Long> {
}