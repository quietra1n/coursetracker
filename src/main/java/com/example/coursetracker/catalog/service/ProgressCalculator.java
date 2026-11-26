package com.example.coursetracker.catalog.service;

import com.example.coursetracker.common.ProgressCalcRequest;
import com.example.coursetracker.common.ProgressCalcResponse;
import org.springframework.stereotype.Component;

import java.time.LocalDate;
import java.time.temporal.ChronoUnit;

/** Процент, статус и предупреждение об отставании — доменная логика catalog, не gateway. */
@Component
public class ProgressCalculator {
    public ProgressCalcResponse calculate(ProgressCalcRequest request) {
        int total = Math.max(0, request.totalModules());
        int done = Math.max(0, Math.min(request.doneModules(), Math.max(total, request.doneModules())));
        int percent = total == 0 ? 0 : (int) Math.round(done * 100.0 / total);
        String status = percent >= 100 ? "done" : (percent > 0 ? "in_progress" : "planned");
        LocalDate today = request.effectiveToday();
        long daysLeft = request.deadline() == null ? Long.MAX_VALUE
                : ChronoUnit.DAYS.between(today, request.deadline());
        String warning = null;
        if (request.deadline() != null && percent < 100 && daysLeft < 0) {
            warning = "Отстаёте от графика: дедлайн " + request.deadline()
                    + " прошли, пройдено " + percent + "%.";
        } else if (request.deadline() != null && percent < 100 && daysLeft < 7) {
            warning = "Отстаёте от графика: до дедлайна " + daysLeft
                    + " дн., пройдено " + percent + "%.";
        } else if (percent < 50 && done == 0) {
            warning = "План ещё не начат: отметьте первый пройденный модуль.";
        }
        return new ProgressCalcResponse(request.courseId(), percent, status, warning, daysLeft);
    }
}
