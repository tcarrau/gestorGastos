package com.tomas.backend.service;

import com.tomas.backend.dto.AddExpenseRequest;
import com.tomas.backend.dto.ExpenseResponse;
import com.tomas.backend.model.Expense;
import com.tomas.backend.model.ExpenseGroup;
import com.tomas.backend.model.ExpenseSplit;
import com.tomas.backend.model.User;
import com.tomas.backend.repository.ExpenseGroupRepository;
import com.tomas.backend.repository.ExpenseRepository;
import com.tomas.backend.repository.ExpenseSplitRepository;
import com.tomas.backend.repository.GroupMemberRepository;
import com.tomas.backend.repository.UserRepository;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.function.Function;
import java.util.stream.Collectors;

@Service
public class ExpenseService {

    private final ExpenseRepository expenseRepository;
    private final ExpenseSplitRepository expenseSplitRepository;
    private final ExpenseGroupRepository groupRepository;
    private final UserRepository userRepository;
    private final GroupMemberRepository groupMemberRepository;

    public ExpenseService(
        ExpenseRepository expenseRepository,
        ExpenseSplitRepository expenseSplitRepository,
        ExpenseGroupRepository groupRepository,
        UserRepository userRepository,
        GroupMemberRepository groupMemberRepository
    ) {
        this.expenseRepository = expenseRepository;
        this.expenseSplitRepository = expenseSplitRepository;
        this.groupRepository = groupRepository;
        this.userRepository = userRepository;
        this.groupMemberRepository = groupMemberRepository;
    }

    @Transactional(readOnly = true)
    public List<ExpenseResponse> findByGroupId(Long groupId) {
        if (!groupRepository.existsById(groupId)) {
            throw new ResponseStatusException(
                HttpStatus.NOT_FOUND,
                "Grupo no encontrado con id: " + groupId
            );
        }

        List<Expense> expenses = expenseRepository.findByGroupIdWithPaidBy(groupId);
        if (expenses.isEmpty()) {
            return List.of();
        }

        List<Long> expenseIds = expenses.stream().map(Expense::getId).toList();
        Map<Long, List<ExpenseSplit>> splitsByExpenseId = expenseSplitRepository
            .findByExpenseIdInWithUser(expenseIds)
            .stream()
            .collect(Collectors.groupingBy(split -> split.getExpense().getId()));

        return expenses.stream()
            .map(expense -> ExpenseResponse.from(
                expense,
                splitsByExpenseId.getOrDefault(expense.getId(), List.of())
            ))
            .toList();
    }

    @Transactional
    public ExpenseResponse create(Long groupId, AddExpenseRequest request) {
        ExpenseGroup group = groupRepository.findById(groupId)
            .orElseThrow(() -> new ResponseStatusException(
                HttpStatus.NOT_FOUND,
                "Grupo no encontrado con id: " + groupId
            ));

        User paidBy = userRepository.findById(request.paidById())
            .orElseThrow(() -> new ResponseStatusException(
                HttpStatus.NOT_FOUND,
                "Usuario pagador no encontrado con id: " + request.paidById()
            ));

        if (!groupMemberRepository.existsByGroupIdAndUserId(groupId, paidBy.getId())) {
            throw new ResponseStatusException(
                HttpStatus.BAD_REQUEST,
                "El usuario que pagó no es miembro de este grupo"
            );
        }

        List<Long> participantIds = request.participantIds();
        Set<Long> uniqueIds = new HashSet<>(participantIds);
        if (uniqueIds.size() != participantIds.size()) {
            throw new ResponseStatusException(
                HttpStatus.BAD_REQUEST,
                "La lista de participantes contiene IDs duplicados"
            );
        }

        Map<Long, User> usersById = userRepository.findAllById(participantIds)
            .stream()
            .collect(Collectors.toMap(User::getId, Function.identity()));

        if (usersById.size() != participantIds.size()) {
            throw new ResponseStatusException(
                HttpStatus.NOT_FOUND,
                "Uno o más participantes no existen"
            );
        }

        for (Long participantId : participantIds) {
            if (!groupMemberRepository.existsByGroupIdAndUserId(groupId, participantId)) {
                throw new ResponseStatusException(
                    HttpStatus.BAD_REQUEST,
                    "El participante con id " + participantId + " no es miembro de este grupo"
                );
            }
        }

        Expense savedExpense = expenseRepository.save(
            new Expense(request.description(), request.amountCents(), group, paidBy)
        );

        int count = participantIds.size();
        long baseShare = request.amountCents() / count;
        long remainder = request.amountCents() % count;

        List<ExpenseSplit> splits = new ArrayList<>(count);
        for (int i = 0; i < count; i++) {
            long owedCents = baseShare + (i < remainder ? 1 : 0);
            User participant = usersById.get(participantIds.get(i));
            splits.add(new ExpenseSplit(savedExpense, participant, owedCents));
        }

        List<ExpenseSplit> savedSplits = expenseSplitRepository.saveAll(splits);
        return ExpenseResponse.from(savedExpense, savedSplits);
    }
}
