package com.example.coursetracker.catalog;

import com.example.coursetracker.catalog.service.ScoringService;
import com.example.coursetracker.common.Course;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.*;

class ScoringServiceTest {
    private final ScoringService scoring = new ScoringService();

    @Test
    void relevantRatedCourseScoresHigherThanIrrelevant() {
        Course java = new Course("1", "Java курс", "Stepik", "Автор", "Java", "middle",
                4, 12, "ru", 0.0, true, 4.8, null, true, "https://example.org", "описание", false, "HTTP 200");
        Course sql = new Course("2", "SQL курс", "Stepik", "Автор", "SQL", "middle",
                8, 12, "ru", 0.0, true, 4.8, null, true, "https://example.org", "описание", false, "HTTP 200");
        ScoringService.Context ctx = new ScoringService.Context("Java", 100.0, "middle", "ru", true, 6);
        double javaScore = scoring.score(java, ctx).score();
        double sqlScore = scoring.score(sql, ctx).score();
        assertTrue(javaScore > sqlScore, "Java-курс должен обойти SQL-курс для цели Java");
        assertTrue(javaScore >= 8.0 && javaScore <= 10.0);
    }

    @Test
    void explanationListsWeightsAndDemoWarning() {
        Course demo = Course.demo("d1", "Java демо", "Stepik", "Java", "middle", 4, 12, 0.0, 4.5, "ru", true, "HTTP 401");
        ScoringService.ScoreResult result = scoring.score(demo,
                new ScoringService.Context("Java", 100.0, "middle", "ru", true, 6));
        assertTrue(result.explanation().contains("цель"));
        assertTrue(result.explanation().contains("рейтинг"));
        assertTrue(result.explanation().contains("демонстрационный"));
        assertTrue(result.score() >= 0 && result.score() <= 10);
    }
}
