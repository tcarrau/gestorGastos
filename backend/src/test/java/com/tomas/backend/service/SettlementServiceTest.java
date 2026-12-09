package com.tomas.backend.service;

import com.tomas.backend.dto.CreateSettlementRequest;
import com.tomas.backend.dto.SettlementResponse;
import com.tomas.backend.model.ExpenseGroup;
import com.tomas.backend.model.GroupMember;
import com.tomas.backend.model.Settlement;
import com.tomas.backend.model.User;
import com.tomas.backend.repository.ExpenseGroupRepository;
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
import java.util.Optional;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class SettlementServiceTest {

    @Mock
    private SettlementRepository settlementRepository;

    @Mock
    private ExpenseGroupRepository groupRepository;

    @Mock
    private GroupMemberRepository groupMemberRepository;

    @InjectMocks
    private SettlementService settlementService;

    @Test
    @DisplayName("Un tercero que no participa de la transferencia recibe 403 Forbidden")
    void thirdPartyCannotMarkTransferAsPaid() {
        CreateSettlementRequest request = new CreateSettlementRequest(1L, 2L, 3500L);

        assertThatThrownBy(() -> settlementService.create(10L, request, 3L))
            .isInstanceOf(ResponseStatusException.class)
            .satisfies(ex -> assertThat(((ResponseStatusException) ex).getStatusCode())
                .isEqualTo(HttpStatus.FORBIDDEN));

        verifyNoInteractions(groupRepository, groupMemberRepository, settlementRepository);
    }

    @Test
    @DisplayName("Tanto el pagador (Ana) como el receptor (Juan) pueden marcar la transferencia como pagada")
    void payerAndReceiverCanMarkTransferAsPaid() {
        ExpenseGroup group = new ExpenseGroup("Asado");
        ReflectionTestUtils.setField(group, "id", 10L);
        User ana = user(1L, "Ana", "ana@mail.com");
        User juan = user(2L, "Juan", "juan@mail.com");

        when(groupRepository.findById(10L)).thenReturn(Optional.of(group));
        when(groupMemberRepository.findByGroupIdWithUser(10L)).thenReturn(List.of(
            new GroupMember(group, ana),
            new GroupMember(group, juan)
        ));
        when(settlementRepository.save(any(Settlement.class))).thenAnswer(inv -> {
            Settlement s = inv.getArgument(0);
            ReflectionTestUtils.setField(s, "id", 99L);
            return s;
        });

        CreateSettlementRequest request = new CreateSettlementRequest(1L, 2L, 3500L);

        SettlementResponse byAna = settlementService.create(10L, request, 1L);
        SettlementResponse byJuan = settlementService.create(10L, request, 2L);

        assertThat(byAna.amountCents()).isEqualTo(3500L);
        assertThat(byJuan.amountCents()).isEqualTo(3500L);
    }

    private static User user(Long id, String name, String email) {
        User u = new User(name, email, "hashed-password");
        ReflectionTestUtils.setField(u, "id", id);
        return u;
    }
}
