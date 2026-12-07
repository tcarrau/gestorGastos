package com.tomas.backend.dto;

import com.tomas.backend.model.GroupMember;

import java.math.BigDecimal;
import java.time.Instant;

public record GroupMemberResponse(
    Long id,
    Long groupId,
    Long userId,
    String userName,
    String userEmail,
    Instant joinedAt
) {
    public static GroupMemberResponse from(GroupMember member) {
        return new GroupMemberResponse(
            member.getId(),
            member.getGroup().getId(),
            member.getUser().getId(),
            member.getUser().getNombre(),
            member.getUser().getEmail(),
            member.getJoinedAt()
        );
    }
}
