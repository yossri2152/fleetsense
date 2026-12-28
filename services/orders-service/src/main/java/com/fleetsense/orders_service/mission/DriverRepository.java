package com.fleetsense.orders_service.mission;

import java.util.Optional;

import org.springframework.data.jpa.repository.JpaRepository;

public interface DriverRepository extends JpaRepository<Driver, Integer> {
    Optional<Driver> findByUserRef(String userRef);
}