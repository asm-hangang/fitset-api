package com.fitset.workout.dto;

import static java.util.stream.Collectors.toMap;

import com.fitset.workout.domain.DailyVolume;
import com.fitset.workout.domain.WorkoutDay;
import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.List;
import java.util.Map;

public record WorkoutCalendarDayResponse(
        LocalDate date,
        int workoutCount,
        int totalActiveDuration,
        BigDecimal totalVolume
) {

    public static List<WorkoutCalendarDayResponse> ofAll(List<WorkoutDay> days, List<DailyVolume> volumes) {
        Map<LocalDate, BigDecimal> volumeByDate = volumes.stream()
                .collect(toMap(DailyVolume::date, DailyVolume::volume));

        return days.stream()
                .map(day -> new WorkoutCalendarDayResponse(
                        day.date(),
                        day.workoutCount(),
                        day.totalActiveDuration(),
                        volumeByDate.getOrDefault(day.date(), BigDecimal.ZERO)))
                .toList();
    }
}
