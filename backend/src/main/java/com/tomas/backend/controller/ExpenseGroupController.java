package com.tomas.backend.controller;

import com.tomas.backend.config.JwtAuthInterceptor;
import com.tomas.backend.dto.CreateGroupRequest;
import com.tomas.backend.model.ExpenseGroup;
import com.tomas.backend.service.ExpenseGroupService;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/api/groups")
@CrossOrigin(origins = "http://localhost:5173")
public class ExpenseGroupController {

    private final ExpenseGroupService groupService;

    public ExpenseGroupController(ExpenseGroupService groupService) {
        this.groupService = groupService;
    }

    @GetMapping
    public List<ExpenseGroup> findAll(
        @RequestAttribute(JwtAuthInterceptor.AUTH_USER_ID_ATTR) Long currentUserId
    ) {
        return groupService.findAllForUser(currentUserId);
    }

    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    public ExpenseGroup create(
        @Valid @RequestBody CreateGroupRequest request,
        @RequestAttribute(JwtAuthInterceptor.AUTH_USER_ID_ATTR) Long currentUserId
    ) {
        return groupService.create(request, currentUserId);
    }
}
