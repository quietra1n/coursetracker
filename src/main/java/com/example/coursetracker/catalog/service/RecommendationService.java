package com.example.coursetracker.catalog.service;

import com.example.coursetracker.common.Course;
import com.example.coursetracker.common.CourseQuery;
import com.example.coursetracker.common.CourseResponse;
import com.example.coursetracker.common.RecommendRequest;
import com.example.coursetracker.common.Recommendation;
import com.example.coursetracker.common.source.CourseSource;
import com.example.coursetracker.catalog.cache.CacheKeyNormalizer;
import com.example.coursetracker.catalog.cache.ResponseCache;
import org.springframework.stereotype.Component;

import java.util.Comparator;

/** Подбор курса под цель: оценка 0–10 + развёрнутое объяснение выбора. */
@Component
public class RecommendationService {
    private final CourseSource source;
    private final ResponseCache cache;
    private final ScoringService scoring;

    public RecommendationService(CourseSource source, ResponseCache cache, ScoringService scoring) {
        this.source = source;
        this.cache = cache;
        this.scoring = scoring;
    }

    public Recommendation recommend(RecommendRequest request) {
        CourseQuery query = new CourseQuery(null, request.level(), null, request.budget(),
                request.language(), request.certificate(), false, 10);
        String key = CacheKeyNormalizer.normalize(query);
        CourseResponse response = cache.get(key, CourseResponse.class).orElseGet(() -> {
            CourseResponse fresh = source.getCourses(query);
            cache.put(key, fresh);
            return fresh;
        });
        if (response.courses().isEmpty()) {
            throw new IllegalStateException("Под заданные фильтры курсов нет. "
                    + "Попробуйте изменить уровень, язык или бюджет.");
        }
        ScoringService.Context ctx = new ScoringService.Context(request.goal(), request.budget(),
                request.level(), request.language(), request.certificate(), request.hoursPerWeek());
        Course best = response.courses().stream()
                .max(Comparator.comparingDouble(c -> scoring.score(c, ctx).score()))
                .orElseThrow();
        ScoringService.ScoreResult result = scoring.score(best, ctx);
        String explanation = "Выбран «" + best.title() + "»: " + result.explanation()
                + (response.demoData() ? " | " + String.join(" | ", response.warnings()) : "");
        return new Recommendation(best, result.score(), explanation);
    }
}
