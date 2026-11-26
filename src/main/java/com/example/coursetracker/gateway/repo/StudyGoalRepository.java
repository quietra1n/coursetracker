package com.example.coursetracker.gateway.repo;

import com.example.coursetracker.gateway.domain.StudyGoalEntity;
import org.springframework.data.jpa.repository.JpaRepository;

public interface StudyGoalRepository extends JpaRepository<StudyGoalEntity, Long> {
}
