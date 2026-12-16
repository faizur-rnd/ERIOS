package com.retail.platform.identity;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import java.time.Instant;
import java.util.List;
import java.util.UUID;

@Repository
public interface RoleAssignmentAuditRepository extends JpaRepository<RoleAssignmentAudit, UUID> {

    @Query("SELECT ra FROM RoleAssignmentAudit ra WHERE ra.user.id = :userId ORDER BY ra.performedAt DESC")
    List<RoleAssignmentAudit> findByUserIdOrderByPerformedAtDesc(@Param("userId") UUID userId);

    @Query("SELECT ra FROM RoleAssignmentAudit ra WHERE ra.role.id = :roleId ORDER BY ra.performedAt DESC")
    List<RoleAssignmentAudit> findByRoleIdOrderByPerformedAtDesc(@Param("roleId") UUID roleId);

    @Query("SELECT ra FROM RoleAssignmentAudit ra WHERE ra.assignmentSource = :source ORDER BY ra.performedAt DESC")
    List<RoleAssignmentAudit> findByAssignmentSourceOrderByPerformedAtDesc(@Param("source") UserRole.AssignmentSource source);

    @Query("SELECT ra FROM RoleAssignmentAudit ra WHERE ra.performedAt >= :since ORDER BY ra.performedAt DESC")
    List<RoleAssignmentAudit> findSince(@Param("since") Instant since);
}