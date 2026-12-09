package com.tomas.backend.controller;

import com.tomas.backend.dto.CreateUserRequest;
import com.tomas.backend.dto.UserDebtResponse;
import com.tomas.backend.dto.UserResponse;
import com.tomas.backend.service.UserService;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/api/users")
@CrossOrigin(origins = "http://localhost:5173")
public class UserController {

    private final UserService userService;

    public UserController(UserService userService) {
        this.userService = userService;
    }

    @GetMapping
    public List<UserResponse> findAll() {
        return userService.findAll();
    }

    @GetMapping("/{userId}/debts")
    public List<UserDebtResponse> findDebts(@PathVariable Long userId) {
        return userService.findDebtsByUserId(userId);
    }

    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    public UserResponse create(@Valid @RequestBody CreateUserRequest request) {
        return userService.create(request);
    }
}
