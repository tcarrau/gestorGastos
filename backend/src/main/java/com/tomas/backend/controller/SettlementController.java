package com.tomas.backend.controller;

import com.tomas.backend.dto.CreateSettlementRequest;
import com.tomas.backend.dto.SettlementResponse;
import com.tomas.backend.service.JwtService;
import com.tomas.backend.service.SettlementService;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.server.ResponseStatusException;

import java.util.List;

@RestController
@RequestMapping("/api/groups/{groupId}/settlements")
@CrossOrigin(origins = "http://localhost:5173")
public class SettlementController {

    private final SettlementService settlementService;
    private final JwtService jwtService;

    public SettlementController(SettlementService settlementService, JwtService jwtService) {
        this.settlementService = settlementService;
        this.jwtService = jwtService;
    }

    @GetMapping
    public List<SettlementResponse> findAll(@PathVariable Long groupId) {
        return settlementService.findByGroupId(groupId);
    }

    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    public SettlementResponse create(
        @PathVariable Long groupId,
        @Valid @RequestBody CreateSettlementRequest request,
        @RequestHeader(value = "Authorization", required = false) String authHeader
    ) {
        Long authenticatedUserId = extractRequiredUserId(authHeader);
        return settlementService.create(groupId, request, authenticatedUserId);
    }

    private Long extractRequiredUserId(String authHeader) {
        if (authHeader == null || !authHeader.startsWith("Bearer ")) {
            throw new ResponseStatusException(
                HttpStatus.UNAUTHORIZED,
                "Debés iniciar sesión para registrar un pago"
            );
        }
        String token = authHeader.substring(7);
        if (!jwtService.isTokenValid(token)) {
            throw new ResponseStatusException(HttpStatus.UNAUTHORIZED, "Token inválido o expirado");
        }
        return jwtService.extractUserId(token);
    }
}
