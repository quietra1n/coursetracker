package com.example.coursetracker.catalog.service;

import com.example.coursetracker.common.Course;
import org.springframework.stereotype.Component;

import java.util.ArrayList;
import java.util.List;
import java.util.Locale;

/** Честный скоринг 0–10: веса объясняются, ничего не округляется «в пользу» курса. */
@Component
public class ScoringService {
    private static final double GOAL_WEIGHT = 3.0;
    private static final double RATING_WEIGHT = 2.0;
    private static final double TIME_WEIGHT = 2.0;
    private static final double PRICE_WEIGHT = 1.5;
    private static final double CERTIFICATE_WEIGHT = 1.0;
    private static final double LANGUAGE_WEIGHT = 0.5;

    public record Context(String goal, Double budget, String level, String language,
                          Boolean certificate, Integer hoursPerWeek) {
    }

    public record ScoreResult(double score, String explanation) {
    }

    public ScoreResult score(Course course, Context ctx) {
        List<String> reasons = new ArrayList<>();

        double goalPoints = goalPoints(course, ctx.goal());
        reasons.add("цель: " + round(goalPoints) + "/" + GOAL_WEIGHT);

        double ratingPoints = course.rating() == null ? 0.0
                : Math.min(RATING_WEIGHT, course.rating() / 5.0 * RATING_WEIGHT);
        reasons.add("рейтинг " + (course.rating() == null ? "не указан" : course.rating())
                + " → " + round(ratingPoints) + "/" + RATING_WEIGHT);

        double timePoints = timePoints(course, ctx.hoursPerWeek());
        reasons.add("нагрузка " + course.hoursPerWeek() + " ч/нед → " + round(timePoints) + "/" + TIME_WEIGHT);

        double pricePoints = pricePoints(course, ctx.budget());
        reasons.add("цена " + (course.price() == null ? "не указана" : course.price())
                + " → " + round(pricePoints) + "/" + PRICE_WEIGHT);

        double certificatePoints = Boolean.TRUE.equals(ctx.certificate())
                ? (course.certificate() ? CERTIFICATE_WEIGHT : 0.0)
                : (course.certificate() ? CERTIFICATE_WEIGHT / 2 : 0.0);
        reasons.add("сертификат " + (course.certificate() ? "есть" : "нет")
                + " → " + round(certificatePoints) + "/" + CERTIFICATE_WEIGHT);

        double languagePoints = languagePoints(course, ctx.language());
        reasons.add("язык " + (course.language() == null ? "не указан" : course.language())
                + " → " + round(languagePoints) + "/" + LANGUAGE_WEIGHT);

        if (course.demo()) {
            reasons.add("ВНИМАНИЕ: курс демонстрационный, источник вернул " + course.sourceStatus());
        }
        double total = Math.max(0, Math.min(10,
                goalPoints + ratingPoints + timePoints + pricePoints + certificatePoints + languagePoints));
        return new ScoreResult(round(total), String.join("; ", reasons));
    }

    private double goalPoints(Course course, String goal) {
        if (goal == null || goal.isBlank()) {
            return GOAL_WEIGHT / 2;
        }
        String g = goal.toLowerCase(Locale.ROOT);
        String topic = course.topic() == null ? "" : course.topic().toLowerCase(Locale.ROOT);
        String title = course.title() == null ? "" : course.title().toLowerCase(Locale.ROOT);
        if (g.contains(topic) || title.contains(g)) {
            return GOAL_WEIGHT;
        }
        if (topic.contains("общий")) {
            return GOAL_WEIGHT / 3;
        }
        return 0.0;
    }

    private double timePoints(Course course, Integer hoursPerWeek) {
        if (hoursPerWeek == null || course.hoursPerWeek() <= 0) {
            return TIME_WEIGHT / 2;
        }
        if (course.hoursPerWeek() <= hoursPerWeek) {
            return TIME_WEIGHT;
        }
        if (course.hoursPerWeek() <= hoursPerWeek + 2) {
            return TIME_WEIGHT / 2;
        }
        return 0.0;
    }

    private double pricePoints(Course course, Double budget) {
        if (Boolean.TRUE.equals(course.free())) {
            return PRICE_WEIGHT;
        }
        if (budget == null || course.price() == null) {
            return PRICE_WEIGHT / 2;
        }
        if (course.price() <= 0) {
            return PRICE_WEIGHT;
        }
        if (course.price() <= budget) {
            return PRICE_WEIGHT;
        }
        return Math.max(0, PRICE_WEIGHT * budget / course.price());
    }

    private double languagePoints(Course course, String language) {
        if (language == null || language.isBlank()) {
            return LANGUAGE_WEIGHT / 2;
        }
        return language.equalsIgnoreCase(course.language()) ? LANGUAGE_WEIGHT : 0.0;
    }

    private static double round(double value) {
        return Math.round(value * 10.0) / 10.0;
    }
}
