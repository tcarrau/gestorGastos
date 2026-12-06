package com.tomas.backend.controller;

import com.tomas.backend.dto.CreateGroupRequest;
import com.tomas.backend.model.ExpenseGroup;
import com.tomas.backend.repository.ExpenseGroupRepository;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/api/groups")
@CrossOrigin(origins = "http://localhost:5173")
public class ExpenseGroupController {

    private final ExpenseGroupRepository repository;

    public ExpenseGroupController(ExpenseGroupRepository repository) {
        this.repository = repository;
    }

    @GetMapping
    public List<ExpenseGroup> findAll() {
        return repository.findAll();
    }

    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    public ExpenseGroup create(@Valid @RequestBody CreateGroupRequest request) {
        return repository.save(new ExpenseGroup(request.name()));
    }
}