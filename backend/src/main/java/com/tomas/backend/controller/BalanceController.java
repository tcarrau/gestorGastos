package com.tomas.backend.controller;

import com.tomas.backend.dto.GroupBalanceResponse;
import com.tomas.backend.service.BalanceService;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api/groups/{groupId}/balances")
@CrossOrigin(origins = "http://localhost:5173")
public class BalanceController {

    private final BalanceService balanceService;

    public BalanceController(BalanceService balanceService) {
        this.balanceService = balanceService;
    }

    @GetMapping
    public GroupBalanceResponse getBalances(@PathVariable Long groupId) {
        return balanceService.getGroupBalance(groupId);
    }
}
