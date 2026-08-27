package com.fitset.workouthistory.dto;

import com.fitset.workouthistory.domain.WorkoutHistory;
import com.fitset.workouthistory.domain.WorkoutMonth;

import java.time.LocalDate;
import java.util.List;
import java.util.Map;
import java.util.TreeMap;
import java.util.stream.Collectors;

public record WorkoutCalendarDayResponse(
        LocalDate date,
        int workoutCount,
        int totalActiveDurationSeconds
) {

    public static List<WorkoutCalendarDayResponse> from(List<WorkoutHistory> workoutHistories) {
        Map<LocalDate, List<WorkoutHistory>> byDate = workoutHistories.stream()
                .collect(Collectors.groupingBy(
                        workoutHistory -> WorkoutMonth.dateAt(workoutHistory.getStartedAt()),
                        TreeMap::new,
                        Collectors.toList()));

        return byDate.entrySet().stream()
                .map(entry -> of(entry.getKey(), entry.getValue()))
                .toList();
    }

    private static WorkoutCalendarDayResponse of(LocalDate date, List<WorkoutHistory> workoutHistories) {
        return new WorkoutCalendarDayResponse(
                date,
                workoutHistories.size(),
                workoutHistories.stream().mapToInt(WorkoutHistory::getActiveDuration).sum());
    }
}
