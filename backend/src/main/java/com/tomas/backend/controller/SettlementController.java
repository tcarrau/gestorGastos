package com.tomas.backend.controller;

import com.tomas.backend.config.JwtAuthInterceptor;
import com.tomas.backend.dto.CreateSettlementRequest;
import com.tomas.backend.dto.SettlementResponse;
import com.tomas.backend.service.GroupAuthorizationService;
import com.tomas.backend.service.SettlementService;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/api/groups/{groupId}/settlements")
@CrossOrigin(origins = "http://localhost:5173")
public class SettlementController {

    private final SettlementService settlementService;
    private final GroupAuthorizationService groupAuthorizationService;

    public SettlementController(
        SettlementService settlementService,
        GroupAuthorizationService groupAuthorizationService
    ) {
        this.settlementService = settlementService;
        this.groupAuthorizationService = groupAuthorizationService;
    }

    @GetMapping
    public List<SettlementResponse> findAll(
        @PathVariable Long groupId,
        @RequestAttribute(JwtAuthInterceptor.AUTH_USER_ID_ATTR) Long currentUserId
    ) {
        groupAuthorizationService.requireMember(groupId, currentUserId);
        return settlementService.findByGroupId(groupId);
    }

    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    public SettlementResponse create(
        @PathVariable Long groupId,
        @Valid @RequestBody CreateSettlementRequest request,
        @RequestAttribute(JwtAuthInterceptor.AUTH_USER_ID_ATTR) Long currentUserId
    ) {
        groupAuthorizationService.requireMember(groupId, currentUserId);
        return settlementService.create(groupId, request, currentUserId);
    }
}
