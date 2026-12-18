package com.skillsync.repository;

import com.skillsync.entity.CareerRole;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.Optional;
import java.util.List;

public interface CareerRoleRepository extends JpaRepository<CareerRole, Long> {
    Optional<CareerRole> findByName(String name);
    List<CareerRole> findByActiveTrueOrderByNameAsc();
    List<CareerRole> findByActiveTrueAndNameContainingIgnoreCaseOrderByNameAsc(String name);
}
