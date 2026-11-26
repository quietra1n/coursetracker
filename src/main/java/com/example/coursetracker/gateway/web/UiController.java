package com.example.coursetracker.gateway.web;

import com.example.coursetracker.common.CourseQuery;
import com.example.coursetracker.common.CourseResponse;
import com.example.coursetracker.common.PlanRequest;
import com.example.coursetracker.common.PlanResponse;
import com.example.coursetracker.common.ProgressUpdateRequest;
import com.example.coursetracker.common.ProgressView;
import com.example.coursetracker.common.RecommendRequest;
import com.example.coursetracker.common.Recommendation;
import com.example.coursetracker.common.Topology;
import com.example.coursetracker.gateway.client.CatalogClient;
import com.example.coursetracker.gateway.service.ProgressService;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.ModelAttribute;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestParam;

import java.time.LocalDate;
import java.util.List;
import java.util.Map;

/** Серверный рендер Thymeleaf: данные приходят из catalog, а не из локальной копии домена. */
@Controller
public class UiController {
    private final CatalogClient catalogClient;
    private final ProgressService progressService;

    public UiController(CatalogClient catalogClient, ProgressService progressService) {
        this.catalogClient = catalogClient;
        this.progressService = progressService;
    }

    @GetMapping("/")
    public String root() {
        return "redirect:/ui/courses";
    }

    @GetMapping("/login")
    public String login(Model model) {
        model.addAttribute("demoUsers", List.of(
                "demo@example.com / demopass123",
                "student@example.com / qwerty123"));
        return "login";
    }

    @GetMapping("/ui/courses")
    public String courses(@ModelAttribute CourseQuery query, Model model) {
        model.addAttribute("query", query);
        model.addAttribute("active", "courses");
        safe(model, () -> {
            CourseResponse response = catalogClient.getCourses(query);
            model.addAttribute("courses", response.courses());
            model.addAttribute("warnings", response.warnings());
            model.addAttribute("sourceStatus", response.sourceStatus());
        });
        return "courses";
    }

    @GetMapping("/ui/plan")
    public String planForm(Model model) {
        model.addAttribute("active", "plan");
        return "plan";
    }

    @PostMapping("/ui/plan")
    public String plan(@RequestParam Map<String, String> form, Model model) {
        model.addAttribute("active", "plan");
        model.addAttribute("form", form);
        try {
            PlanRequest request = new PlanRequest(
                    form.get("goal"), intValue(form, "weeks", 12), intValue(form, "hoursPerWeek", 6),
                    doubleValue(form, "budget"), form.getOrDefault("priority", "скорость"),
                    intValue(form, "courseCount", 3));
            model.addAttribute("plan", catalogClient.plan(request));
        } catch (RuntimeException e) {
            model.addAttribute("error", message(e));
        }
        return "plan";
    }

    @GetMapping("/ui/recommend")
    public String recommendForm(Model model) {
        model.addAttribute("active", "recommend");
        return "recommend";
    }

    @PostMapping("/ui/recommend")
    public String recommend(@RequestParam Map<String, String> form, Model model) {
        model.addAttribute("active", "recommend");
        model.addAttribute("form", form);
        try {
            RecommendRequest request = new RecommendRequest(
                    form.get("goal"), emptyToNull(form.get("level")), doubleValue(form, "budget"),
                    emptyToNull(form.get("language")),
                    form.containsKey("certificate"), intValue(form, "hoursPerWeek", 6));
            model.addAttribute("recommendation", catalogClient.recommend(request));
        } catch (RuntimeException e) {
            model.addAttribute("error", message(e));
        }
        return "recommend";
    }

    @GetMapping("/ui/progress")
    public String progress(@AuthenticationPrincipal String email, Model model) {
        model.addAttribute("active", "progress");
        safe(model, () -> model.addAttribute("progress", progressService.list(email)));
        return "progress";
    }

    @PostMapping("/ui/progress")
    public String saveProgress(@AuthenticationPrincipal String email,
                               @RequestParam Map<String, String> form, Model model) {
        model.addAttribute("active", "progress");
        try {
            ProgressUpdateRequest request = new ProgressUpdateRequest(
                    form.get("courseId"), form.get("title"),
                    intValue(form, "doneModules", 0), intValue(form, "totalModules", 10),
                    form.get("deadline") == null || form.get("deadline").isBlank()
                            ? null : LocalDate.parse(form.get("deadline")),
                    form.get("notes"));
            progressService.save(email, request);
            model.addAttribute("saved", "Прогресс сохранён в PostgreSQL.");
        } catch (RuntimeException e) {
            model.addAttribute("error", message(e));
        }
        model.addAttribute("progress", progressService.list(email));
        return "progress";
    }

    @GetMapping("/ui/topology")
    public String topology(Model model) {
        model.addAttribute("active", "topology");
        safe(model, () -> model.addAttribute("topology",
                new Topology.GatewayTopology("gateway", catalogClient.info())));
        return "topology";
    }

    private void safe(Model model, Runnable action) {
        try {
            action.run();
        } catch (RuntimeException e) {
            model.addAttribute("error", message(e));
        }
    }

    private String message(RuntimeException e) {
        return e.getMessage() == null ? e.getClass().getSimpleName() : e.getMessage();
    }

    private static int intValue(Map<String, String> form, String key, int defaultValue) {
        String value = form.get(key);
        if (value == null || value.isBlank()) {
            return defaultValue;
        }
        try {
            return Integer.parseInt(value.trim());
        } catch (NumberFormatException e) {
            return defaultValue;
        }
    }

    private static Double doubleValue(Map<String, String> form, String key) {
        String value = form.get(key);
        if (value == null || value.isBlank()) {
            return null;
        }
        try {
            return Double.valueOf(value.trim());
        } catch (NumberFormatException e) {
            return null;
        }
    }

    private static String emptyToNull(String value) {
        return value == null || value.isBlank() ? null : value;
    }
}
