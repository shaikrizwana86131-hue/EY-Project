package com.skillsync.repository;

import com.skillsync.entity.SkillGapSnapshotItem;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;

public interface SkillGapSnapshotItemRepository extends JpaRepository<SkillGapSnapshotItem, Long> {
    List<SkillGapSnapshotItem> findBySnapshotIdOrderByPriorityOrderAsc(Long snapshotId);
}
