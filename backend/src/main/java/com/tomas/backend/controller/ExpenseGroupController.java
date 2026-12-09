package com.tomas.backend.controller;

import com.tomas.backend.dto.CreateGroupRequest;
import com.tomas.backend.model.ExpenseGroup;
import com.tomas.backend.service.ExpenseGroupService;
import com.tomas.backend.service.JwtService;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.server.ResponseStatusException;

import java.util.List;

@RestController
@RequestMapping("/api/groups")
@CrossOrigin(origins = "http://localhost:5173")
public class ExpenseGroupController {

    private final ExpenseGroupService groupService;
    private final JwtService jwtService;

    public ExpenseGroupController(ExpenseGroupService groupService, JwtService jwtService) {
        this.groupService = groupService;
        this.jwtService = jwtService;
    }

    @GetMapping
    public List<ExpenseGroup> findAll(
        @RequestHeader(value = "Authorization", required = false) String authHeader
    ) {
        Long userId = extractOptionalUserId(authHeader);
        return groupService.findAllForUser(userId);
    }

    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    public ExpenseGroup create(
        @Valid @RequestBody CreateGroupRequest request,
        @RequestHeader(value = "Authorization", required = false) String authHeader
    ) {
        Long userId = extractOptionalUserId(authHeader);
        return groupService.create(request, userId);
    }

    private Long extractOptionalUserId(String authHeader) {
        if (authHeader == null || authHeader.isBlank()) {
            return null;
        }
        if (!authHeader.startsWith("Bearer ")) {
            throw new ResponseStatusException(HttpStatus.UNAUTHORIZED, "Token inválido");
        }
        String token = authHeader.substring(7);
        if (!jwtService.isTokenValid(token)) {
            throw new ResponseStatusException(HttpStatus.UNAUTHORIZED, "Token inválido o expirado");
        }
        return jwtService.extractUserId(token);
    }
}
