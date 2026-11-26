package com.example.coursetracker.catalog.web;

import com.example.coursetracker.common.CourseQuery;
import com.example.coursetracker.common.CourseResponse;
import com.example.coursetracker.common.PlanRequest;
import com.example.coursetracker.common.PlanResponse;
import com.example.coursetracker.common.ProgressCalcRequest;
import com.example.coursetracker.common.ProgressCalcResponse;
import com.example.coursetracker.common.RecommendRequest;
import com.example.coursetracker.common.Recommendation;
import com.example.coursetracker.common.Topology;
import com.example.coursetracker.catalog.client.ProviderClient;
import com.example.coursetracker.catalog.service.CatalogService;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.ModelAttribute;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.Map;

/** Внутренние эндпоинты: nginx их не проксирует, доступны только в appnet. */
@RestController
@RequestMapping("/internal")
public class InternalController {
    private final CatalogService catalogService;
    private final ProviderClient providerClient;

    public InternalController(CatalogService catalogService, ProviderClient providerClient) {
        this.catalogService = catalogService;
        this.providerClient = providerClient;
    }

    @GetMapping("/courses")
    public CourseResponse courses(@ModelAttribute CourseQuery query) {
        return catalogService.getCourses(query);
    }

    @PostMapping("/plan")
    public PlanResponse plan(@RequestBody PlanRequest request) {
        return catalogService.plan(request);
    }

    @PostMapping("/recommend")
    public Recommendation recommend(@RequestBody RecommendRequest request) {
        return catalogService.recommend(request);
    }

    @PostMapping("/progress")
    public ProgressCalcResponse progress(@RequestBody ProgressCalcRequest request) {
        return catalogService.calculateProgress(request);
    }

    @GetMapping("/progress")
    public Map<String, String> progressInfo() {
        return Map.of("service", "catalog", "progress", "POST /internal/progress считает процент и статус");
    }

    /** Один вызов /internal/info = реальный HTTP catalog -> provider для /api/topology. */
    @GetMapping("/info")
    public Topology.CatalogTopology info() {
        return new Topology.CatalogTopology("catalog", providerClient.info());
    }
}
