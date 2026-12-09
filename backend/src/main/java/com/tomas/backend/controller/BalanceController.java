package com.tomas.backend.controller;

import com.tomas.backend.config.JwtAuthInterceptor;
import com.tomas.backend.dto.GroupBalanceResponse;
import com.tomas.backend.service.BalanceService;
import com.tomas.backend.service.GroupAuthorizationService;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api/groups/{groupId}/balances")
@CrossOrigin(origins = "http://localhost:5173")
public class BalanceController {

    private final BalanceService balanceService;
    private final GroupAuthorizationService groupAuthorizationService;

    public BalanceController(
        BalanceService balanceService,
        GroupAuthorizationService groupAuthorizationService
    ) {
        this.balanceService = balanceService;
        this.groupAuthorizationService = groupAuthorizationService;
    }

    @GetMapping
    public GroupBalanceResponse getBalances(
        @PathVariable Long groupId,
        @RequestAttribute(JwtAuthInterceptor.AUTH_USER_ID_ATTR) Long currentUserId
    ) {
        groupAuthorizationService.requireMember(groupId, currentUserId);
        return balanceService.getGroupBalance(groupId);
    }
}
