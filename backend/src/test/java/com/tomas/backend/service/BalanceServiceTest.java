package com.tomas.backend.service;

import com.tomas.backend.dto.GroupBalanceResponse;
import com.tomas.backend.dto.MemberBalanceResponse;
import com.tomas.backend.dto.TransferResponse;
import com.tomas.backend.dto.UserSummary;
import com.tomas.backend.model.Expense;
import com.tomas.backend.model.ExpenseGroup;
import com.tomas.backend.model.ExpenseSplit;
import com.tomas.backend.model.GroupMember;
import com.tomas.backend.model.Settlement;
import com.tomas.backend.model.User;
import com.tomas.backend.repository.ExpenseGroupRepository;
import com.tomas.backend.repository.ExpenseRepository;
import com.tomas.backend.repository.ExpenseSplitRepository;
import com.tomas.backend.repository.GroupMemberRepository;
import com.tomas.backend.repository.SettlementRepository;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.http.HttpStatus;
import org.springframework.test.util.ReflectionTestUtils;
import org.springframework.web.server.ResponseStatusException;

import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class BalanceServiceTest {

    @Mock
    private ExpenseGroupRepository groupRepository;

    @Mock
    private GroupMemberRepository groupMemberRepository;

    @Mock
    private ExpenseRepository expenseRepository;

    @Mock
    private ExpenseSplitRepository expenseSplitRepository;

    @Mock
    private SettlementRepository settlementRepository;

    @InjectMocks
    private BalanceService balanceService;

    private final UserSummary alice = new UserSummary(1L, "Alice", "alice@mail.com");
    private final UserSummary bob = new UserSummary(2L, "Bob", "bob@mail.com");
    private final UserSummary carol = new UserSummary(3L, "Carol", "carol@mail.com");
    private final UserSummary dave = new UserSummary(4L, "Dave", "dave@mail.com");

    @Test
    @DisplayName("Devuelve lista vacía cuando todos los miembros están en cero")
    void returnsEmptyTransfersWhenAllBalancesAreZero() {
        List<MemberBalanceResponse> balances = List.of(
            balance(alice, 5000, 5000),
            balance(bob, 3000, 3000)
        );

        List<TransferResponse> transfers = balanceService.computeMinimalTransfers(balances);

        assertThat(transfers).isEmpty();
    }

    @Test
    @DisplayName("Un solo pagador dividido en partes iguales entre 3 genera 2 transferencias")
    void singlePayerSplitEquallyAmongThreeMembers() {
        // Alice pagó 9000, a cada uno le correspondían 3000 -> Alice +6000, Bob -3000, Carol -3000
        List<MemberBalanceResponse> balances = List.of(
            balance(alice, 9000, 3000),
            balance(bob, 0, 3000),
            balance(carol, 0, 3000)
        );

        List<TransferResponse> transfers = balanceService.computeMinimalTransfers(balances);

        assertThat(transfers).containsExactly(
            new TransferResponse(bob, alice, 3000L),
            new TransferResponse(carol, alice, 3000L)
        );
    }

    @Test
    @DisplayName("Maneja centavos no divisibles sin perder ni un centavo")
    void handlesNonDivisibleCentsWithoutRoundingLoss() {
        // Gasto de 10000 entre 3 -> 3334, 3333, 3333
        List<MemberBalanceResponse> balances = List.of(
            balance(alice, 10000, 3334),
            balance(bob, 0, 3333),
            balance(carol, 0, 3333)
        );

        List<TransferResponse> transfers = balanceService.computeMinimalTransfers(balances);

        assertThat(transfers).containsExactly(
            new TransferResponse(bob, alice, 3333L),
            new TransferResponse(carol, alice, 3333L)
        );
        long totalTransferred = transfers.stream().mapToLong(TransferResponse::amountCents).sum();
        assertThat(totalTransferred).isEqualTo(6666L);
    }

    @Test
    @DisplayName("Simplifica una cadena de deudas (A -> B -> C) en una sola transferencia (A -> C)")
    void simplifiesDebtChainIntoSingleTransfer() {
        // Alice -2000, Bob 0 (pagó 2000 y debía 2000), Carol +2000
        List<MemberBalanceResponse> balances = List.of(
            balance(alice, 0, 2000),
            balance(bob, 2000, 2000),
            balance(carol, 2000, 0)
        );

        List<TransferResponse> transfers = balanceService.computeMinimalTransfers(balances);

        assertThat(transfers).containsExactly(
            new TransferResponse(alice, carol, 2000L)
        );
    }

    @Test
    @DisplayName("Empareja múltiples deudores y acreedores con transferencias mínimas")
    void handlesMultipleDebtorsAndMultipleCreditors() {
        // Alice +5000, Bob +2000, Carol -4000, Dave -3000
        // Greedy:
        // 1) Carol (-4000) -> Alice (+5000): 4000 (Alice queda +1000)
        // 2) Dave (-3000) -> Bob (+2000): 2000 (Dave queda -1000)
        // 3) Dave (-1000) -> Alice (+1000): 1000
        List<MemberBalanceResponse> balances = List.of(
            balance(alice, 5000, 0),
            balance(bob, 2000, 0),
            balance(carol, 0, 4000),
            balance(dave, 0, 3000)
        );

        List<TransferResponse> transfers = balanceService.computeMinimalTransfers(balances);

        assertThat(transfers).containsExactly(
            new TransferResponse(carol, alice, 4000L),
            new TransferResponse(dave, bob, 2000L),
            new TransferResponse(dave, alice, 1000L)
        );
    }

    @Test
    @DisplayName("getGroupBalance lanza 404 si el grupo no existe")
    void getGroupBalanceThrowsNotFoundWhenGroupDoesNotExist() {
        when(groupRepository.existsById(99L)).thenReturn(false);

        assertThatThrownBy(() -> balanceService.getGroupBalance(99L))
            .isInstanceOf(ResponseStatusException.class)
            .satisfies(ex -> assertThat(((ResponseStatusException) ex).getStatusCode())
                .isEqualTo(HttpStatus.NOT_FOUND));

        verifyNoInteractions(groupMemberRepository, expenseRepository, expenseSplitRepository, settlementRepository);
    }

    @Test
    @DisplayName("getGroupBalance devuelve saldos en 0 y sin transferencias si el grupo no tiene gastos")
    void getGroupBalanceReturnsZeroBalancesWhenNoExpenses() {
        ExpenseGroup group = group(1L, "Viaje");
        User u1 = user(1L, "Alice", "alice@mail.com");
        User u2 = user(2L, "Bob", "bob@mail.com");

        when(groupRepository.existsById(1L)).thenReturn(true);
        when(groupMemberRepository.findByGroupIdWithUser(1L)).thenReturn(List.of(
            new GroupMember(group, u1),
            new GroupMember(group, u2)
        ));
        when(expenseRepository.findByGroupIdWithPaidBy(1L)).thenReturn(List.of());
        when(settlementRepository.findByGroupIdWithUsers(1L)).thenReturn(List.of());

        GroupBalanceResponse response = balanceService.getGroupBalance(1L);

        assertThat(response.groupId()).isEqualTo(1L);
        assertThat(response.transfers()).isEmpty();
        assertThat(response.balances()).containsExactly(
            balance(alice, 0, 0),
            balance(bob, 0, 0)
        );
        verifyNoInteractions(expenseSplitRepository);
    }

    @Test
    @DisplayName("getGroupBalance calcula netos y transferencias mínimas a partir de gastos y splits")
    void getGroupBalanceCalculatesNetBalancesAndTransfersFromExpenses() {
        ExpenseGroup group = group(1L, "Asado");
        User u1 = user(1L, "Alice", "alice@mail.com");
        User u2 = user(2L, "Bob", "bob@mail.com");
        User u3 = user(3L, "Carol", "carol@mail.com");

        // Gasto 1: Alice paga 6000 dividido entre los 3 (2000 c/u)
        Expense e1 = expense(10L, "Carne", 6000L, group, u1);
        // Gasto 2: Bob paga 3000 dividido entre Bob y Carol (1500 c/u)
        Expense e2 = expense(11L, "Bebidas", 3000L, group, u2);

        when(groupRepository.existsById(1L)).thenReturn(true);
        when(groupMemberRepository.findByGroupIdWithUser(1L)).thenReturn(List.of(
            new GroupMember(group, u1),
            new GroupMember(group, u2),
            new GroupMember(group, u3)
        ));
        when(expenseRepository.findByGroupIdWithPaidBy(1L)).thenReturn(List.of(e1, e2));
        when(settlementRepository.findByGroupIdWithUsers(1L)).thenReturn(List.of());
        when(expenseSplitRepository.findByExpenseIdInWithUser(List.of(10L, 11L))).thenReturn(List.of(
            new ExpenseSplit(e1, u1, 2000L),
            new ExpenseSplit(e1, u2, 2000L),
            new ExpenseSplit(e1, u3, 2000L),
            new ExpenseSplit(e2, u2, 1500L),
            new ExpenseSplit(e2, u3, 1500L)
        ));

        GroupBalanceResponse response = balanceService.getGroupBalance(1L);

        // Netos esperados:
        // Alice: pagó 6000, debía 2000 -> neto +4000
        // Bob:   pagó 3000, debía 3500 -> neto -500
        // Carol: pagó 0,    debía 3500 -> neto -3500
        assertThat(response.balances()).containsExactly(
            balance(alice, 6000, 2000),
            balance(bob, 3000, 3500),
            balance(carol, 0, 3500)
        );
        assertThat(response.transfers()).containsExactly(
            new TransferResponse(carol, alice, 3500L),
            new TransferResponse(bob, alice, 500L)
        );
    }

    @Test
    @DisplayName("getGroupBalance descuenta pagos parciales y totales registrados en Settlement")
    void getGroupBalanceAccountsForSettlements() {
        ExpenseGroup group = group(1L, "Viaje");
        User u1 = user(1L, "Alice", "alice@mail.com");
        User u2 = user(2L, "Bob", "bob@mail.com");
        User u3 = user(3L, "Carol", "carol@mail.com");

        // Alice paga 6000 entre los 3 (2000 c/u): Alice +4000, Bob -2000, Carol -2000
        Expense e1 = expense(10L, "Hotel", 6000L, group, u1);
        // Bob salda toda su deuda (2000) y Carol hace un pago parcial (500)
        Settlement s1 = new Settlement(group, u2, u1, 2000L);
        Settlement s2 = new Settlement(group, u3, u1, 500L);

        when(groupRepository.existsById(1L)).thenReturn(true);
        when(groupMemberRepository.findByGroupIdWithUser(1L)).thenReturn(List.of(
            new GroupMember(group, u1),
            new GroupMember(group, u2),
            new GroupMember(group, u3)
        ));
        when(expenseRepository.findByGroupIdWithPaidBy(1L)).thenReturn(List.of(e1));
        when(expenseSplitRepository.findByExpenseIdInWithUser(List.of(10L))).thenReturn(List.of(
            new ExpenseSplit(e1, u1, 2000L),
            new ExpenseSplit(e1, u2, 2000L),
            new ExpenseSplit(e1, u3, 2000L)
        ));
        when(settlementRepository.findByGroupIdWithUsers(1L)).thenReturn(List.of(s1, s2));

        GroupBalanceResponse response = balanceService.getGroupBalance(1L);

        // Netos después de los pagos: Alice +1500, Bob 0, Carol -1500
        assertThat(response.balances()).containsExactly(
            new MemberBalanceResponse(alice, 6000L, 2000L, 1500L),
            new MemberBalanceResponse(bob, 0L, 2000L, 0L),
            new MemberBalanceResponse(carol, 0L, 2000L, -1500L)
        );
        assertThat(response.transfers()).containsExactly(
            new TransferResponse(carol, alice, 1500L)
        );
    }

    private static MemberBalanceResponse balance(UserSummary user, long paid, long owed) {
        return new MemberBalanceResponse(user, paid, owed, paid - owed);
    }

    private static ExpenseGroup group(Long id, String name) {
        ExpenseGroup g = new ExpenseGroup(name);
        ReflectionTestUtils.setField(g, "id", id);
        return g;
    }

    private static User user(Long id, String name, String email) {
        User u = new User(name, email, "hashed-password");
        ReflectionTestUtils.setField(u, "id", id);
        return u;
    }

    private static Expense expense(Long id, String description, Long amountCents, ExpenseGroup group, User paidBy) {
        Expense e = new Expense(description, amountCents, group, paidBy);
        ReflectionTestUtils.setField(e, "id", id);
        return e;
    }
}
