package com.tomas.backend.service;

import com.tomas.backend.dto.CreateUserRequest;
import com.tomas.backend.dto.GroupBalanceResponse;
import com.tomas.backend.dto.TransferResponse;
import com.tomas.backend.dto.UserDebtResponse;
import com.tomas.backend.dto.UserResponse;
import com.tomas.backend.model.ExpenseGroup;
import com.tomas.backend.model.User;
import com.tomas.backend.repository.GroupMemberRepository;
import com.tomas.backend.repository.UserRepository;
import org.springframework.cache.annotation.Cacheable;
import org.springframework.http.HttpStatus;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

import java.util.ArrayList;
import java.util.List;

@Service
public class UserService {

    private final UserRepository userRepository;
    private final GroupMemberRepository groupMemberRepository;
    private final BalanceService balanceService;
    private final PasswordEncoder passwordEncoder;

    public UserService(
        UserRepository userRepository,
        GroupMemberRepository groupMemberRepository,
        BalanceService balanceService,
        PasswordEncoder passwordEncoder
    ) {
        this.userRepository = userRepository;
        this.groupMemberRepository = groupMemberRepository;
        this.balanceService = balanceService;
        this.passwordEncoder = passwordEncoder;
    }

    @Transactional(readOnly = true)
    public List<UserResponse> findAll() {
        return userRepository.findAll()
            .stream()
            .map(UserResponse::from)
            .toList();
    }

    @Cacheable(value = "userDebts", key = "#userId")
    @Transactional(readOnly = true)
    public List<UserDebtResponse> findDebtsByUserId(Long userId) {
        if (!userRepository.existsById(userId)) {
            throw new ResponseStatusException(
                HttpStatus.NOT_FOUND,
                "Usuario no encontrado con id: " + userId
            );
        }

        List<ExpenseGroup> groups = groupMemberRepository.findGroupsByUserId(userId);
        List<UserDebtResponse> debts = new ArrayList<>();

        for (ExpenseGroup group : groups) {
            GroupBalanceResponse groupBalance = balanceService.getGroupBalance(group.getId());
            List<TransferResponse> userTransfers = groupBalance.transfers()
                .stream()
                .filter(t -> userId.equals(t.fromUser().id()))
                .toList();

            if (!userTransfers.isEmpty()) {
                long totalOwedCents = userTransfers.stream()
                    .mapToLong(TransferResponse::amountCents)
                    .sum();
                debts.add(new UserDebtResponse(
                    group.getId(),
                    group.getName(),
                    totalOwedCents,
                    userTransfers
                ));
            }
        }

        return debts;
    }

    @Transactional
    public UserResponse create(CreateUserRequest request) {
        if (userRepository.existsByEmail(request.email())) {
            throw new ResponseStatusException(
                HttpStatus.CONFLICT,
                "Ya existe un usuario con el email: " + request.email()
            );
        }

        String passwordHash = passwordEncoder.encode(request.password());
        User saved = userRepository.save(new User(request.name(), request.email(), passwordHash));
        return UserResponse.from(saved);
    }
}
