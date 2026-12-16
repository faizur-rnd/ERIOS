package com.retail.platform.subscription;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

@Repository
public interface PlanRepository extends JpaRepository<Plan, UUID> {

    Optional<Plan> findByCode(String code);

    List<Plan> findByActiveTrue();

    @Query("SELECT p FROM Plan p WHERE p.active = true AND p.planType = :type")
    List<Plan> findActiveByType(@Param("type") Plan.PlanType type);
}