package com.tomas.backend.controller;

import com.tomas.backend.config.JwtAuthInterceptor;
import com.tomas.backend.dto.AddExpenseRequest;
import com.tomas.backend.dto.ExpenseResponse;
import com.tomas.backend.service.ExpenseService;
import com.tomas.backend.service.GroupAuthorizationService;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/api/groups/{groupId}/expenses")
@CrossOrigin(origins = "http://localhost:5173")
public class ExpenseController {

    private final ExpenseService expenseService;
    private final GroupAuthorizationService groupAuthorizationService;

    public ExpenseController(
        ExpenseService expenseService,
        GroupAuthorizationService groupAuthorizationService
    ) {
        this.expenseService = expenseService;
        this.groupAuthorizationService = groupAuthorizationService;
    }

    @GetMapping
    public List<ExpenseResponse> findAll(
        @PathVariable Long groupId,
        @RequestAttribute(JwtAuthInterceptor.AUTH_USER_ID_ATTR) Long currentUserId
    ) {
        groupAuthorizationService.requireMember(groupId, currentUserId);
        return expenseService.findByGroupId(groupId);
    }

    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    public ExpenseResponse create(
        @PathVariable Long groupId,
        @Valid @RequestBody AddExpenseRequest request,
        @RequestAttribute(JwtAuthInterceptor.AUTH_USER_ID_ATTR) Long currentUserId
    ) {
        groupAuthorizationService.requireMember(groupId, currentUserId);
        return expenseService.create(groupId, request);
    }
}
