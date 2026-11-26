package com.example.coursetracker.catalog.service;

import com.example.coursetracker.common.CourseQuery;
import com.example.coursetracker.common.CourseResponse;
import com.example.coursetracker.common.PlanRequest;
import com.example.coursetracker.common.PlanResponse;
import com.example.coursetracker.common.ProgressCalcRequest;
import com.example.coursetracker.common.ProgressCalcResponse;
import com.example.coursetracker.common.RecommendRequest;
import com.example.coursetracker.common.Recommendation;
import com.example.coursetracker.common.source.CourseSource;
import com.example.coursetracker.catalog.cache.CacheKeyNormalizer;
import com.example.coursetracker.catalog.cache.ResponseCache;
import org.springframework.stereotype.Service;

/** Фасад домена catalog: кэш + вызов provider + построение плана/рекомендаций. */
@Service
public class CatalogService {
    private final CourseSource source;
    private final ResponseCache cache;
    private final PlanService planService;
    private final ProgressCalculator progressCalculator;
    private final RecommendationService recommendationService;

    public CatalogService(CourseSource source, ResponseCache cache, PlanService planService,
                          ProgressCalculator progressCalculator, RecommendationService recommendationService) {
        this.source = source;
        this.cache = cache;
        this.planService = planService;
        this.progressCalculator = progressCalculator;
        this.recommendationService = recommendationService;
    }

    public CourseResponse getCourses(CourseQuery query) {
        String key = CacheKeyNormalizer.normalize(query);
        return cache.get(key, CourseResponse.class)
                .orElseGet(() -> {
                    CourseResponse fresh = source.getCourses(query);
                    cache.put(key, fresh);
                    return fresh;
                });
    }

    public PlanResponse plan(PlanRequest request) {
        CourseQuery query = new CourseQuery(null, null, null, request.budget(), null, null, false, 10);
        return planService.build(request, getCourses(query).courses());
    }

    public Recommendation recommend(RecommendRequest request) {
        return recommendationService.recommend(request);
    }

    public ProgressCalcResponse calculateProgress(ProgressCalcRequest request) {
        return progressCalculator.calculate(request);
    }
}
