package com.starbank.recommender.repository.rules;

import com.starbank.recommender.entity.DynamicRule;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

public interface DynamicRuleRepository extends JpaRepository<DynamicRule, UUID> {
    Optional<DynamicRule> findByProductId(String productId);

    void deleteByProductId(String productId);


    @Modifying
    @Query("UPDATE DynamicRule r SET r.counter = r.counter + 1 WHERE r.id = :id")
    void incrementCounter(@Param("id") UUID id);


    @Query("SELECT r.id, r.counter FROM DynamicRule r")
    List<Object[]> findAllIdAndCounter();
}