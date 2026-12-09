package com.tomas.backend.service;

import com.tomas.backend.dto.AddExpenseRequest;
import com.tomas.backend.dto.ExpenseResponse;
import com.tomas.backend.model.Expense;
import com.tomas.backend.model.ExpenseGroup;
import com.tomas.backend.model.ExpenseSplit;
import com.tomas.backend.model.GroupMember;
import com.tomas.backend.model.User;
import com.tomas.backend.repository.ExpenseGroupRepository;
import com.tomas.backend.repository.ExpenseRepository;
import com.tomas.backend.repository.ExpenseSplitRepository;
import com.tomas.backend.repository.GroupMemberRepository;
import org.springframework.cache.annotation.CacheEvict;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.stream.Collectors;

@Service
public class ExpenseService {

    private final ExpenseRepository expenseRepository;
    private final ExpenseSplitRepository expenseSplitRepository;
    private final ExpenseGroupRepository groupRepository;
    private final GroupMemberRepository groupMemberRepository;

    public ExpenseService(
        ExpenseRepository expenseRepository,
        ExpenseSplitRepository expenseSplitRepository,
        ExpenseGroupRepository groupRepository,
        GroupMemberRepository groupMemberRepository
    ) {
        this.expenseRepository = expenseRepository;
        this.expenseSplitRepository = expenseSplitRepository;
        this.groupRepository = groupRepository;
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

    @CacheEvict(value = "userDebts", allEntries = true)
    @Transactional
    public ExpenseResponse create(Long groupId, AddExpenseRequest request) {
        List<Long> participantIds = request.participantIds();
        Set<Long> uniqueIds = new HashSet<>(participantIds);
        if (uniqueIds.size() != participantIds.size()) {
            throw new ResponseStatusException(
                HttpStatus.BAD_REQUEST,
                "La lista de participantes contiene IDs duplicados"
            );
        }

        ExpenseGroup group = groupRepository.findById(groupId)
            .orElseThrow(() -> new ResponseStatusException(
                HttpStatus.NOT_FOUND,
                "Grupo no encontrado con id: " + groupId
            ));

        Map<Long, User> membersById = groupMemberRepository.findByGroupIdWithUser(groupId)
            .stream()
            .collect(Collectors.toMap(gm -> gm.getUser().getId(), GroupMember::getUser));

        User paidBy = membersById.get(request.paidById());
        if (paidBy == null) {
            throw new ResponseStatusException(
                HttpStatus.BAD_REQUEST,
                "El usuario que pagó no es miembro de este grupo"
            );
        }

        for (Long participantId : participantIds) {
            if (!membersById.containsKey(participantId)) {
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
            User participant = membersById.get(participantIds.get(i));
            splits.add(new ExpenseSplit(savedExpense, participant, owedCents));
        }

        List<ExpenseSplit> savedSplits = expenseSplitRepository.saveAll(splits);
        return ExpenseResponse.from(savedExpense, savedSplits);
    }
}
