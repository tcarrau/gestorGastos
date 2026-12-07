package com.tomas.backend.controller;

import com.tomas.backend.dto.AddExpenseRequest;
import com.tomas.backend.dto.ExpenseResponse;
import com.tomas.backend.service.ExpenseService;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/api/groups/{groupId}/expenses")
@CrossOrigin(origins = "http://localhost:5173")
public class ExpenseController {

    private final ExpenseService expenseService;

    public ExpenseController(ExpenseService expenseService) {
        this.expenseService = expenseService;
    }

    @GetMapping
    public List<ExpenseResponse> findAll(@PathVariable Long groupId) {
        return expenseService.findByGroupId(groupId);
    }

    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    public ExpenseResponse create(
        @PathVariable Long groupId,
        @Valid @RequestBody AddExpenseRequest request
    ) {
        return expenseService.create(groupId, request);
    }
}
