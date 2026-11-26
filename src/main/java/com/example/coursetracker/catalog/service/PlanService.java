package com.example.coursetracker.catalog.service;

import com.example.coursetracker.common.Course;
import com.example.coursetracker.common.PlanRequest;
import com.example.coursetracker.common.PlanResponse;
import com.example.coursetracker.common.PlanWeek;
import org.springframework.stereotype.Component;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.Locale;

/** Понедельный план с честным сравнением доступных и требуемых часов. */
@Component
public class PlanService {
    private final ScoringService scoring;

    public PlanService(ScoringService scoring) {
        this.scoring = scoring;
    }

    public PlanResponse build(PlanRequest request, List<Course> candidates) {
        int count = request.effectiveCourseCount();
        if (request.weeks() <= 0) {
            throw new IllegalStateException("Количество недель должно быть больше нуля.");
        }
        if (request.hoursPerWeek() <= 0) {
            throw new IllegalStateException("Нагрузка должна быть больше нуля часов в неделю.");
        }
        if (count <= 0) {
            throw new IllegalStateException("Количество курсов должно быть больше нуля.");
        }
        // Граничный случай из ТЗ: 1 час в неделю на 20 курсов физически невыполним.
        if (request.hoursPerWeek() < count) {
            throw new IllegalStateException("Невозможно построить план: " + request.hoursPerWeek()
                    + " ч в неделю на " + count + " курсов. Каждому курсу нужно минимум 1 ч в неделю. "
                    + "Увеличьте еженедельную нагрузку или уменьшите число курсов.");
        }
        if (candidates == null || candidates.isEmpty()) {
            throw new IllegalStateException("Каталог не вернул курсов для построения плана. "
                    + "Проверьте фильтры или повторите запрос позже.");
        }

        ScoringService.Context ctx = new ScoringService.Context(request.goal(), request.budget(),
                null, null, certificateRequired(request.priority()), request.hoursPerWeek());
        List<Scored> ranked = candidates.stream()
                .map(c -> new Scored(c, scoring.score(c, ctx).score()))
                .sorted(Comparator.comparingDouble(Scored::score).reversed())
                .toList();
        List<Course> selected = ranked.stream().limit(count).map(Scored::course).toList();
        List<Course> ordered = orderByPriority(selected, request.priority());

        List<PlanWeek> weeks = new ArrayList<>();
        boolean sequential = "глубина".equalsIgnoreCase(request.priority() == null ? "" : request.priority());
        for (int week = 1; week <= request.weeks(); week++) {
            if (sequential) {
                int index = Math.min(ordered.size() - 1, (week - 1) * ordered.size() / request.weeks());
                Course course = ordered.get(index);
                weeks.add(new PlanWeek(week, course.id(), course.title(), request.hoursPerWeek(),
                        "глубокое погружение: только «" + course.title() + "»"));
            } else {
                Course primary = ordered.get((week - 1) % ordered.size());
                double each = (double) request.hoursPerWeek() / ordered.size();
                weeks.add(new PlanWeek(week, primary.id(), primary.title(), each,
                        "параллельно " + ordered.size() + " курсов, по " + round(each) + " ч каждому"));
            }
        }

        int availableHours = request.weeks() * request.hoursPerWeek();
        int requiredHours = selected.stream()
                .mapToInt(c -> c.weeks() > 0 && c.hoursPerWeek() > 0 ? c.weeks() * c.hoursPerWeek() : 0)
                .sum();
        int plannedHours = Math.min(availableHours, Math.max(requiredHours, availableHours / 2));

        List<String> bottlenecks = new ArrayList<>();
        if (requiredHours > availableHours) {
            bottlenecks.add("Не хватает часов: курсы требуют ≈" + requiredHours
                    + " ч, доступно " + availableHours + " ч.");
        }
        if (request.budget() != null && selected.stream()
                .filter(c -> c.price() != null && c.price() > request.budget()).count() > 0) {
            bottlenecks.add("Некоторые выбранные курсы дороже бюджета " + request.budget() + ".");
        }
        if (selected.stream().anyMatch(Course::demo)) {
            bottlenecks.add("Часть курсов демонстрационная: платформы не открыли данные. "
                    + "Реальные курсы не выдумывались.");
        }

        List<String> alternatives = new ArrayList<>();
        alternatives.add("Увеличьте нагрузку до " + Math.max(request.hoursPerWeek() + 1,
                (int) Math.ceil((double) requiredHours / request.weeks())) + " ч/нед.");
        alternatives.add("Сократите число курсов до " + Math.max(1, request.hoursPerWeek()) + ".");
        alternatives.add("Растяните план до "
                + Math.max(request.weeks() + 1, (int) Math.ceil((double) requiredHours / request.hoursPerWeek()))
                + " недель.");

        StringBuilder explanation = new StringBuilder("Выбраны курсы с максимальным баллом по весам: "
                + "цель 3, рейтинг 2, нагрузка 2, цена 1.5, сертификат 1, язык 0.5. ");
        ranked.stream().limit(Math.min(3, ranked.size())).forEach(s ->
                explanation.append("«").append(s.course().title()).append("» — ")
                        .append(s.score()).append("/10; "));
        explanation.append("Приоритет «").append(request.priority() == null ? "скорость" : request.priority())
                .append("»: ").append(sequential ? "курсы изучаются последовательно."
                : "курсы идут параллельно, часы делятся поровну.");

        double avgWeeks = selected.stream().mapToInt(Course::weeks).filter(w -> w > 0).average().orElse(request.weeks());
        int parallel = sequential ? 1 : selected.size();
        long done3m = Math.round(13.0 / Math.max(1.0, avgWeeks) * parallel);
        long done6m = Math.round(26.0 / Math.max(1.0, avgWeeks) * parallel);
        String forecast3m = "За 3 месяца (~13 недель): ≈" + done3m + " курсов при текущем темпе.";
        String forecast6m = "За 6 месяцев (~26 недель): ≈" + done6m + " курсов при текущем темпе.";

        return new PlanResponse(weeks, selected.size(), availableHours, plannedHours,
                explanation.toString(), bottlenecks, alternatives, forecast3m, forecast6m,
                selected.stream().anyMatch(Course::demo));
    }

    private Boolean certificateRequired(String priority) {
        return priority != null && priority.toLowerCase(Locale.ROOT).contains("сертификат");
    }

    private List<Course> orderByPriority(List<Course> selected, String priority) {
        if (priority == null) {
            return selected;
        }
        if (priority.toLowerCase(Locale.ROOT).contains("сертификат")) {
            return selected.stream().sorted(Comparator.comparing(Course::certificate).reversed()).toList();
        }
        return selected;
    }

    private static double round(double v) {
        return Math.round(v * 10.0) / 10.0;
    }

    private record Scored(Course course, double score) {
    }
}
