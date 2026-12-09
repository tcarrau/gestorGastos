package com.tomas.backend.service;

import com.tomas.backend.dto.CreateGroupRequest;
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
public class ExpenseGroupService {

    private final ExpenseGroupRepository groupRepository;
    private final GroupMemberRepository groupMemberRepository;
    private final UserRepository userRepository;

    public ExpenseGroupService(
        ExpenseGroupRepository groupRepository,
        GroupMemberRepository groupMemberRepository,
        UserRepository userRepository
    ) {
        this.groupRepository = groupRepository;
        this.groupMemberRepository = groupMemberRepository;
        this.userRepository = userRepository;
    }

    @Transactional(readOnly = true)
    public List<ExpenseGroup> findAllForUser(Long userId) {
        if (userId == null) {
            return groupRepository.findAll();
        }
        return groupMemberRepository.findGroupsByUserId(userId);
    }

    @Transactional
    public ExpenseGroup create(CreateGroupRequest request, Long creatorUserId) {
        ExpenseGroup savedGroup = groupRepository.save(new ExpenseGroup(request.name()));

        if (creatorUserId != null) {
            User creator = userRepository.findById(creatorUserId)
                .orElseThrow(() -> new ResponseStatusException(
                    HttpStatus.NOT_FOUND,
                    "Usuario no encontrado con id: " + creatorUserId
                ));
            groupMemberRepository.save(new GroupMember(savedGroup, creator));
        }

        return savedGroup;
    }
}
