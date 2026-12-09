package com.tomas.backend.repository;

import com.tomas.backend.model.Settlement;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.List;

public interface SettlementRepository extends JpaRepository<Settlement, Long> {
    @Query("""
        SELECT s FROM Settlement s
        JOIN FETCH s.fromUser
        JOIN FETCH s.toUser
        WHERE s.group.id = :groupId
        ORDER BY s.paidAt DESC
        """)
    List<Settlement> findByGroupIdWithUsers(@Param("groupId") Long groupId);
}
