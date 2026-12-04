package com.fleetsense.alert_service.alert;

import java.util.List;

import org.springframework.data.jpa.repository.JpaRepository;

public interface AlertRepository extends JpaRepository<Alert, Integer> {
    List<Alert> findByStatusOrderByCreatedAtDesc(String status);
    List<Alert> findBySeverityOrderByCreatedAtDesc(String severity);
    List<Alert> findAllByOrderByCreatedAtDesc();
}