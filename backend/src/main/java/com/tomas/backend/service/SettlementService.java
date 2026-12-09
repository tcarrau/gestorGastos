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
import org.springframework.cache.annotation.CacheEvict;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;

@Service
public class SettlementService {

    private final SettlementRepository settlementRepository;
    private final ExpenseGroupRepository groupRepository;
    private final GroupMemberRepository groupMemberRepository;

    public SettlementService(
        SettlementRepository settlementRepository,
        ExpenseGroupRepository groupRepository,
        GroupMemberRepository groupMemberRepository
    ) {
        this.settlementRepository = settlementRepository;
        this.groupRepository = groupRepository;
        this.groupMemberRepository = groupMemberRepository;
    }

    @Transactional(readOnly = true)
    public List<SettlementResponse> findByGroupId(Long groupId) {
        if (!groupRepository.existsById(groupId)) {
            throw new ResponseStatusException(
                HttpStatus.NOT_FOUND,
                "Grupo no encontrado con id: " + groupId
            );
        }

        return settlementRepository.findByGroupIdWithUsers(groupId)
            .stream()
            .map(SettlementResponse::from)
            .toList();
    }

    @CacheEvict(value = "userDebts", allEntries = true)
    @Transactional
    public SettlementResponse create(Long groupId, CreateSettlementRequest request, Long authenticatedUserId) {
        if (authenticatedUserId == null || (
            !authenticatedUserId.equals(request.fromUserId())
                && !authenticatedUserId.equals(request.toUserId())
        )) {
            throw new ResponseStatusException(
                HttpStatus.FORBIDDEN,
                "Solo el pagador o el receptor de la transferencia pueden marcarla como pagada"
            );
        }

        if (request.fromUserId().equals(request.toUserId())) {
            throw new ResponseStatusException(
                HttpStatus.BAD_REQUEST,
                "El pagador y el receptor no pueden ser la misma persona"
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

        User fromUser = membersById.get(request.fromUserId());
        if (fromUser == null) {
            throw new ResponseStatusException(
                HttpStatus.BAD_REQUEST,
                "El usuario que paga no es miembro de este grupo"
            );
        }

        User toUser = membersById.get(request.toUserId());
        if (toUser == null) {
            throw new ResponseStatusException(
                HttpStatus.BAD_REQUEST,
                "El usuario que recibe no es miembro de este grupo"
            );
        }

        Settlement saved = settlementRepository.save(
            new Settlement(group, fromUser, toUser, request.amountCents())
        );
        return SettlementResponse.from(saved);
    }
}
