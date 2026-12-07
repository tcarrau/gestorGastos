package com.tomas.backend.controller;

import com.tomas.backend.dto.AddGroupMemberRequest;
import com.tomas.backend.dto.GroupMemberResponse;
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

    public GroupMemberController(GroupMemberService groupMemberService) {
        this.groupMemberService = groupMemberService;
    }

    @GetMapping
    public List<GroupMemberResponse> findByGroupId(@PathVariable Long groupId) {
        return groupMemberService.findByGroupId(groupId);
    }

    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    public GroupMemberResponse addMember(
        @PathVariable Long groupId,
        @Valid @RequestBody AddGroupMemberRequest request
    ) {
        return groupMemberService.addMember(groupId, request);
    }
}
