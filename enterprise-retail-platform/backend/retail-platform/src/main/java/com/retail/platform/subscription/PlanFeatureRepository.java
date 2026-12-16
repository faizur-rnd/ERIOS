package com.retail.platform.subscription;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

@Repository
public interface PlanFeatureRepository extends JpaRepository<PlanFeature, UUID> {

    List<PlanFeature> findByPlanId(UUID planId);

    @Query("SELECT pf FROM PlanFeature pf WHERE pf.plan.id = :planId AND pf.included = true")
    List<PlanFeature> findIncludedByPlanId(@Param("planId") UUID planId);
}