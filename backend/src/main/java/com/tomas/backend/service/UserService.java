package com.tomas.backend.service;

import com.tomas.backend.dto.CreateUserRequest;
import com.tomas.backend.dto.UserDebtResponse;
import com.tomas.backend.dto.UserResponse;
import com.tomas.backend.model.User;
import com.tomas.backend.repository.ExpenseSplitRepository;
import com.tomas.backend.repository.UserRepository;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

import java.util.List;

@Service
public class UserService {

    private final UserRepository userRepository;
    private final ExpenseSplitRepository expenseSplitRepository;

    public UserService(UserRepository userRepository, ExpenseSplitRepository expenseSplitRepository) {
        this.userRepository = userRepository;
        this.expenseSplitRepository = expenseSplitRepository;
    }

    @Transactional(readOnly = true)
    public List<UserResponse> findAll() {
        return userRepository.findAll()
            .stream()
            .map(UserResponse::from)
            .toList();
    }

    @Transactional(readOnly = true)
    public List<UserDebtResponse> findDebtsByUserId(Long userId) {
        if (!userRepository.existsById(userId)) {
            throw new ResponseStatusException(
                HttpStatus.NOT_FOUND,
                "Usuario no encontrado con id: " + userId
            );
        }

        return expenseSplitRepository.findDebtsByUserId(userId)
            .stream()
            .map(UserDebtResponse::from)
            .toList();
    }

    @Transactional
    public UserResponse create(CreateUserRequest request) {
        if (userRepository.existsByEmail(request.email())) {
            throw new ResponseStatusException(
                HttpStatus.CONFLICT,
                "Ya existe un usuario con el email: " + request.email()
            );
        }

        User saved = userRepository.save(new User(request.name(), request.email()));
        return UserResponse.from(saved);
    }
}
