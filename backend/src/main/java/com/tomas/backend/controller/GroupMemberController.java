package com.tomas.backend.controller;

import com.tomas.backend.config.JwtAuthInterceptor;
import com.tomas.backend.dto.AddGroupMemberRequest;
import com.tomas.backend.dto.GroupMemberResponse;
import com.tomas.backend.service.GroupAuthorizationService;
import com.tomas.backend.service.GroupMemberService;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/api/groups/{groupId}/members")
@CrossOrigin(origins = "http://localhost:5173")
public class GroupMemberController {

    private final GroupMemberService groupMemberService;
    private final GroupAuthorizationService groupAuthorizationService;

    public GroupMemberController(
        GroupMemberService groupMemberService,
        GroupAuthorizationService groupAuthorizationService
    ) {
        this.groupMemberService = groupMemberService;
        this.groupAuthorizationService = groupAuthorizationService;
    }

    @GetMapping
    public List<GroupMemberResponse> findByGroupId(
        @PathVariable Long groupId,
        @RequestAttribute(JwtAuthInterceptor.AUTH_USER_ID_ATTR) Long currentUserId
    ) {
        groupAuthorizationService.requireMember(groupId, currentUserId);
        return groupMemberService.findByGroupId(groupId);
    }

    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    public GroupMemberResponse addMember(
        @PathVariable Long groupId,
        @Valid @RequestBody AddGroupMemberRequest request,
        @RequestAttribute(JwtAuthInterceptor.AUTH_USER_ID_ATTR) Long currentUserId
    ) {
        groupAuthorizationService.requireMember(groupId, currentUserId);
        return groupMemberService.addMember(groupId, request);
    }
}
