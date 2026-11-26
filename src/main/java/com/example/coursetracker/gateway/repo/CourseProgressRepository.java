package com.example.coursetracker.gateway.repo;

import com.example.coursetracker.gateway.domain.CourseProgressEntity;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.Optional;

public interface CourseProgressRepository extends JpaRepository<CourseProgressEntity, Long> {
    List<CourseProgressEntity> findAllByUserIdOrderByUpdatedAtDesc(Long userId);

    Optional<CourseProgressEntity> findByUserIdAndCourseId(Long userId, String courseId);
}
