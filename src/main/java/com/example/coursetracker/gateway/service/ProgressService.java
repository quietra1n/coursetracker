package com.example.coursetracker.gateway.service;

import com.example.coursetracker.common.ProgressCalcRequest;
import com.example.coursetracker.common.ProgressCalcResponse;
import com.example.coursetracker.common.ProgressUpdateRequest;
import com.example.coursetracker.common.ProgressView;
import com.example.coursetracker.gateway.client.CatalogClient;
import com.example.coursetracker.gateway.domain.CourseProgressEntity;
import com.example.coursetracker.gateway.domain.UserEntity;
import com.example.coursetracker.gateway.repo.CourseProgressRepository;
import com.example.coursetracker.gateway.repo.UserRepository;
import com.example.coursetracker.gateway.web.GatewayException;
import org.springframework.stereotype.Service;

import java.time.Instant;
import java.time.LocalDate;
import java.util.List;

/** Единственное место, где прогресс сохраняется в PostgreSQL (через gateway). */
@Service
public class ProgressService {
    private final UserRepository users;
    private final CourseProgressRepository progress;
    private final CatalogClient catalogClient;

    public ProgressService(UserRepository users, CourseProgressRepository progress, CatalogClient catalogClient) {
        this.users = users;
        this.progress = progress;
        this.catalogClient = catalogClient;
    }

    public List<ProgressView> list(String email) {
        UserEntity user = user(email);
        return progress.findAllByUserIdOrderByUpdatedAtDesc(user.getId()).stream()
                .map(this::toView)
                .toList();
    }

    public ProgressView save(String email, ProgressUpdateRequest request) {
        UserEntity user = user(email);
        if (request.courseId() == null || request.courseId().isBlank()) {
            throw new GatewayException(400, "Не указан courseId");
        }
        if (request.totalModules() < 0 || request.doneModules() < 0) {
            throw new GatewayException(400, "Количество модулей не может быть отрицательным");
        }
        ProgressCalcResponse calculated = catalogClient.progress(new ProgressCalcRequest(
                request.courseId(), request.doneModules(), request.totalModules(),
                request.deadline(), LocalDate.now()));

        CourseProgressEntity entity = progress.findByUserIdAndCourseId(user.getId(), request.courseId())
                .orElseGet(CourseProgressEntity::new);
        entity.setUserId(user.getId());
        entity.setCourseId(request.courseId());
        entity.setTitle(request.title() == null || request.title().isBlank()
                ? request.courseId() : request.title());
        entity.setDoneModules(request.doneModules());
        entity.setTotalModules(request.totalModules());
        entity.setPercent(calculated.percent());
        entity.setStatus(calculated.status());
        entity.setDeadline(request.deadline());
        entity.setNotes(request.notes());
        entity.setUpdatedAt(Instant.now());
        return toView(progress.save(entity));
    }

    private UserEntity user(String email) {
        return users.findByEmail(email)
                .orElseThrow(() -> new GatewayException(401, "Пользователь не найден"));
    }

    private ProgressView toView(CourseProgressEntity entity) {
        ProgressCalcResponse calculated = catalogClient.progress(new ProgressCalcRequest(
                entity.getCourseId(), entity.getDoneModules(), entity.getTotalModules(),
                entity.getDeadline(), LocalDate.now()));
        return new ProgressView(entity.getId(), entity.getCourseId(), entity.getTitle(),
                entity.getDoneModules(), entity.getTotalModules(), calculated.percent(),
                calculated.status(), entity.getDeadline(), entity.getNotes(), calculated.warning());
    }
}
