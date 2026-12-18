package com.skillsync.repository;

import com.skillsync.entity.Skill;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.Optional;
import java.util.List;

public interface SkillRepository extends JpaRepository<Skill, Long> {
    Optional<Skill> findByName(String name);

    @Query("""
        select s from Skill s
        where s.active = true
          and (:search is null or lower(s.name) like lower(concat('%', :search, '%'))
               or lower(s.description) like lower(concat('%', :search, '%')))
          and (:category is null or lower(s.category) = lower(:category))
        order by s.name
        """)
    List<Skill> searchActive(@Param("search") String search, @Param("category") String category);
}
