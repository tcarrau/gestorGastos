package com.tomas.backend.service;

import com.tomas.backend.dto.AddGroupMemberRequest;
import com.tomas.backend.dto.GroupMemberResponse;
import com.tomas.backend.model.ExpenseGroup;
import com.tomas.backend.model.GroupMember;
import com.tomas.backend.model.User;
import com.tomas.backend.repository.ExpenseGroupRepository;
import com.tomas.backend.repository.GroupMemberRepository;
import com.tomas.backend.repository.UserRepository;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

import java.util.List;

@Service
public class GroupMemberService {

    private final ExpenseGroupRepository groupRepository;
    private final UserRepository userRepository;
    private final GroupMemberRepository groupMemberRepository;

    public GroupMemberService(
        ExpenseGroupRepository groupRepository,
        UserRepository userRepository,
        GroupMemberRepository groupMemberRepository
    ) {
        this.groupRepository = groupRepository;
        this.userRepository = userRepository;
        this.groupMemberRepository = groupMemberRepository;
    }

    @Transactional(readOnly = true)
    public List<GroupMemberResponse> findByGroupId(Long groupId) {
        if (!groupRepository.existsById(groupId)) {
            throw new ResponseStatusException(
                HttpStatus.NOT_FOUND,
                "Grupo no encontrado con id: " + groupId
            );
        }

        return groupMemberRepository.findByGroupIdWithUser(groupId)
            .stream()
            .map(GroupMemberResponse::from)
            .toList();
    }

    @Transactional
    public GroupMemberResponse addMember(Long groupId, AddGroupMemberRequest request) {
        ExpenseGroup group = groupRepository.findById(groupId)
            .orElseThrow(() -> new ResponseStatusException(
                HttpStatus.NOT_FOUND,
                "Grupo no encontrado con id: " + groupId
            ));

        User user = userRepository.findByEmail(request.email())
            .orElseThrow(() -> new ResponseStatusException(
                HttpStatus.NOT_FOUND,
                "Usuario no encontrado con email: " + request.email()
            ));

        if (groupMemberRepository.existsByGroupIdAndUserId(group.getId(), user.getId())) {
            throw new ResponseStatusException(
                HttpStatus.CONFLICT,
                "El usuario ya es miembro de este grupo"
            );
        }

        GroupMember saved = groupMemberRepository.save(new GroupMember(group, user));
        return GroupMemberResponse.from(saved);
    }
}
