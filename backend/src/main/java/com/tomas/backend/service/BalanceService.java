package com.tomas.backend.service;

import com.tomas.backend.dto.GroupBalanceResponse;
import com.tomas.backend.dto.MemberBalanceResponse;
import com.tomas.backend.dto.TransferResponse;
import com.tomas.backend.dto.UserSummary;
import com.tomas.backend.model.Expense;
import com.tomas.backend.model.ExpenseSplit;
import com.tomas.backend.model.GroupMember;
import com.tomas.backend.model.Settlement;
import com.tomas.backend.repository.ExpenseGroupRepository;
import com.tomas.backend.repository.ExpenseRepository;
import com.tomas.backend.repository.ExpenseSplitRepository;
import com.tomas.backend.repository.GroupMemberRepository;
import com.tomas.backend.repository.SettlementRepository;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.PriorityQueue;

@Service
public class BalanceService {

    private final ExpenseGroupRepository groupRepository;
    private final GroupMemberRepository groupMemberRepository;
    private final ExpenseRepository expenseRepository;
    private final ExpenseSplitRepository expenseSplitRepository;
    private final SettlementRepository settlementRepository;

    public BalanceService(
        ExpenseGroupRepository groupRepository,
        GroupMemberRepository groupMemberRepository,
        ExpenseRepository expenseRepository,
        ExpenseSplitRepository expenseSplitRepository,
        SettlementRepository settlementRepository
    ) {
        this.groupRepository = groupRepository;
        this.groupMemberRepository = groupMemberRepository;
        this.expenseRepository = expenseRepository;
        this.expenseSplitRepository = expenseSplitRepository;
        this.settlementRepository = settlementRepository;
    }

    @Transactional(readOnly = true)
    public GroupBalanceResponse getGroupBalance(Long groupId) {
        if (!groupRepository.existsById(groupId)) {
            throw new ResponseStatusException(
                HttpStatus.NOT_FOUND,
                "Grupo no encontrado con id: " + groupId
            );
        }

        List<GroupMember> members = groupMemberRepository.findByGroupIdWithUser(groupId);
        List<Expense> expenses = expenseRepository.findByGroupIdWithPaidBy(groupId);
        List<Settlement> settlements = settlementRepository.findByGroupIdWithUsers(groupId);

        Map<Long, UserSummary> usersById = new LinkedHashMap<>();
        Map<Long, Long> paidByUserId = new HashMap<>();
        Map<Long, Long> owedByUserId = new HashMap<>();
        Map<Long, Long> settlementDeltaByUserId = new HashMap<>();

        for (GroupMember member : members) {
            UserSummary summary = UserSummary.from(member.getUser());
            usersById.put(summary.id(), summary);
        }

        if (!expenses.isEmpty()) {
            for (Expense expense : expenses) {
                UserSummary payer = UserSummary.from(expense.getPaidBy());
                usersById.putIfAbsent(payer.id(), payer);
                paidByUserId.merge(payer.id(), expense.getAmountCents(), Long::sum);
            }

            List<Long> expenseIds = expenses.stream().map(Expense::getId).toList();
            List<ExpenseSplit> splits = expenseSplitRepository.findByExpenseIdInWithUser(expenseIds);

            for (ExpenseSplit split : splits) {
                UserSummary participant = UserSummary.from(split.getUser());
                usersById.putIfAbsent(participant.id(), participant);
                owedByUserId.merge(participant.id(), split.getOwedCents(), Long::sum);
            }
        }

        for (Settlement settlement : settlements) {
            UserSummary from = UserSummary.from(settlement.getFromUser());
            UserSummary to = UserSummary.from(settlement.getToUser());
            usersById.putIfAbsent(from.id(), from);
            usersById.putIfAbsent(to.id(), to);
            settlementDeltaByUserId.merge(from.id(), settlement.getAmountCents(), Long::sum);
            settlementDeltaByUserId.merge(to.id(), -settlement.getAmountCents(), Long::sum);
        }

        List<MemberBalanceResponse> balances = new ArrayList<>(usersById.size());
        for (UserSummary user : usersById.values()) {
            long totalPaid = paidByUserId.getOrDefault(user.id(), 0L);
            long totalOwed = owedByUserId.getOrDefault(user.id(), 0L);
            long settlementDelta = settlementDeltaByUserId.getOrDefault(user.id(), 0L);
            long net = totalPaid - totalOwed + settlementDelta;
            balances.add(new MemberBalanceResponse(user, totalPaid, totalOwed, net));
        }

        List<TransferResponse> transfers = computeMinimalTransfers(balances);
        return new GroupBalanceResponse(groupId, balances, transfers);
    }

    /**
     * Empareja deudores (neto < 0) con acreedores (neto > 0) usando colas de prioridad
     * (mayor monto primero) para generar las transferencias mínimas en centavos.
     */
    public List<TransferResponse> computeMinimalTransfers(List<MemberBalanceResponse> balances) {
        Comparator<UserAmount> byAmountDescThenIdAsc = Comparator
            .comparingLong(UserAmount::amountCents).reversed()
            .thenComparing(ua -> ua.user().id(), Comparator.nullsLast(Comparator.naturalOrder()));

        PriorityQueue<UserAmount> debtors = new PriorityQueue<>(byAmountDescThenIdAsc);
        PriorityQueue<UserAmount> creditors = new PriorityQueue<>(byAmountDescThenIdAsc);

        for (MemberBalanceResponse balance : balances) {
            long net = balance.netBalanceCents();
            if (net < 0) {
                debtors.add(new UserAmount(balance.user(), -net));
            } else if (net > 0) {
                creditors.add(new UserAmount(balance.user(), net));
            }
        }

        List<TransferResponse> transfers = new ArrayList<>();

        while (!debtors.isEmpty() && !creditors.isEmpty()) {
            UserAmount debtor = debtors.poll();
            UserAmount creditor = creditors.poll();

            long settled = Math.min(debtor.amountCents(), creditor.amountCents());
            transfers.add(new TransferResponse(debtor.user(), creditor.user(), settled));

            long remainingDebt = debtor.amountCents() - settled;
            long remainingCredit = creditor.amountCents() - settled;

            if (remainingDebt > 0) {
                debtors.add(new UserAmount(debtor.user(), remainingDebt));
            }
            if (remainingCredit > 0) {
                creditors.add(new UserAmount(creditor.user(), remainingCredit));
            }
        }

        return transfers;
    }

    private record UserAmount(UserSummary user, long amountCents) {}
}
