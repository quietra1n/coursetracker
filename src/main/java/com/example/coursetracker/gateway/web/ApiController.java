package com.example.coursetracker.gateway.web;

import com.example.coursetracker.common.CourseQuery;
import com.example.coursetracker.common.CourseResponse;
import com.example.coursetracker.common.LoginRequest;
import com.example.coursetracker.common.LoginResponse;
import com.example.coursetracker.common.PlanRequest;
import com.example.coursetracker.common.PlanResponse;
import com.example.coursetracker.common.ProgressUpdateRequest;
import com.example.coursetracker.common.ProgressView;
import com.example.coursetracker.common.RecommendRequest;
import com.example.coursetracker.common.Recommendation;
import com.example.coursetracker.common.Topology;
import com.example.coursetracker.gateway.client.CatalogClient;
import com.example.coursetracker.gateway.service.AuthService;
import com.example.coursetracker.gateway.service.ProgressService;
import org.springframework.http.HttpHeaders;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.ModelAttribute;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;
import java.util.Map;

/** Публичный фасад: всё, что видит браузер, проходит через gateway. */
@RestController
@RequestMapping("/api")
public class ApiController {
    private final AuthService authService;
    private final CatalogClient catalogClient;
    private final ProgressService progressService;

    public ApiController(AuthService authService, CatalogClient catalogClient, ProgressService progressService) {
        this.authService = authService;
        this.catalogClient = catalogClient;
        this.progressService = progressService;
    }

    @PostMapping("/auth/login")
    public ResponseEntity<LoginResponse> login(@RequestBody LoginRequest request) {
        LoginResponse response = authService.login(request);
        String cookie = "access_token=" + response.accessToken()
                + "; Path=/; HttpOnly; SameSite=Lax; Max-Age=" + response.expiresIn();
        return ResponseEntity.ok()
                .header(HttpHeaders.SET_COOKIE, cookie)
                .body(response);
    }

    @GetMapping("/courses")
    public CourseResponse courses(@ModelAttribute CourseQuery query) {
        return catalogClient.getCourses(query);
    }

    @PostMapping("/plan")
    public PlanResponse plan(@RequestBody PlanRequest request) {
        return catalogClient.plan(request);
    }

    @PostMapping("/recommend")
    public Recommendation recommend(@RequestBody RecommendRequest request) {
        return catalogClient.recommend(request);
    }

    /** Один запрос проходит gateway -> catalog -> provider (три JVM). */
    @GetMapping("/topology")
    public Topology.GatewayTopology topology() {
        return new Topology.GatewayTopology("gateway", catalogClient.info());
    }

    @GetMapping("/progress")
    public List<ProgressView> progress(@AuthenticationPrincipal String email) {
        return progressService.list(email);
    }

    @PostMapping("/progress")
    public ProgressView saveProgress(@AuthenticationPrincipal String email,
                                     @RequestBody ProgressUpdateRequest request) {
        return progressService.save(email, request);
    }

    @GetMapping("/me")
    public Map<String, String> me(@AuthenticationPrincipal String email) {
        return Map.of("email", email == null ? "anonymous" : email);
    }
}
