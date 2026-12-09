package com.tomas.backend.service;

import com.tomas.backend.repository.ExpenseGroupRepository;
import com.tomas.backend.repository.GroupMemberRepository;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.web.server.ResponseStatusException;

@Service
public class GroupAuthorizationService {

    private final ExpenseGroupRepository groupRepository;
    private final GroupMemberRepository groupMemberRepository;

    public GroupAuthorizationService(
        ExpenseGroupRepository groupRepository,
        GroupMemberRepository groupMemberRepository
    ) {
        this.groupRepository = groupRepository;
        this.groupMemberRepository = groupMemberRepository;
    }

    public void requireMember(Long groupId, Long userId) {
        if (!groupRepository.existsById(groupId)) {
            throw new ResponseStatusException(
                HttpStatus.NOT_FOUND,
                "Grupo no encontrado con id: " + groupId
            );
        }
        if (userId == null || !groupMemberRepository.existsByGroupIdAndUserId(groupId, userId)) {
            throw new ResponseStatusException(
                HttpStatus.FORBIDDEN,
                "No tenés permiso para acceder a este grupo"
            );
        }
    }
}
