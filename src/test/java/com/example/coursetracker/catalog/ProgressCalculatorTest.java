package com.example.coursetracker.catalog;

import com.example.coursetracker.catalog.service.ProgressCalculator;
import com.example.coursetracker.common.ProgressCalcRequest;
import com.example.coursetracker.common.ProgressCalcResponse;
import org.junit.jupiter.api.Test;

import java.time.LocalDate;

import static org.junit.jupiter.api.Assertions.*;

class ProgressCalculatorTest {
    private final ProgressCalculator calculator = new ProgressCalculator();

    @Test
    void calculatesPercentAndStatus() {
        ProgressCalcResponse result = calculator.calculate(new ProgressCalcRequest(
                "c1", 3, 10, LocalDate.of(2026, 3, 1), LocalDate.of(2026, 2, 1)));
        assertEquals(30, result.percent());
        assertEquals("in_progress", result.status());
        assertEquals(28, result.daysLeft());
    }

    @Test
    void warnsWhenDeadlinePassed() {
        ProgressCalcResponse result = calculator.calculate(new ProgressCalcRequest(
                "c1", 4, 10, LocalDate.of(2026, 1, 1), LocalDate.of(2026, 2, 1)));
        assertNotNull(result.warning());
        assertTrue(result.warning().contains("Отстаёте от графика"));
        assertEquals("in_progress", result.status());
    }

    @Test
    void doneWhenAllModulesComplete() {
        ProgressCalcResponse result = calculator.calculate(new ProgressCalcRequest(
                "c1", 10, 10, null, LocalDate.of(2026, 2, 1)));
        assertEquals(100, result.percent());
        assertEquals("done", result.status());
    }
}
