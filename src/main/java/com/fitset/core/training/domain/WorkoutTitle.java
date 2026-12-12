package com.fitset.core.training.domain;

import static java.util.stream.Collectors.joining;

import com.fitset.core.exercise.domain.MuscleCategory;
import java.time.Instant;
import java.time.ZoneId;
import java.time.ZonedDateTime;
import java.time.format.TextStyle;
import java.util.List;
import java.util.Locale;

public final class WorkoutTitle {
    private static final ZoneId KST = ZoneId.of("Asia/Seoul");

    private WorkoutTitle() {}

    public static String of(Instant startedAt, List<MuscleCategory> primaryMuscles) {
        ZonedDateTime started = startedAt.atZone(KST);
        String weekday = started.getDayOfWeek().getDisplayName(TextStyle.FULL, Locale.KOREAN);
        String timeOfDay = timeOfDayOf(started.getHour());
        if (primaryMuscles.isEmpty()) {
            return "%s %s 운동".formatted(weekday, timeOfDay);
        }

        return "%s %s %s 운동"
                .formatted(
                        weekday,
                        timeOfDay,
                        primaryMuscles.stream().map(MuscleCategory::getName).collect(joining("·")));
    }

    private static String timeOfDayOf(int hour) {
        if (hour < 6) {
            return "새벽";
        }
        if (hour < 12) {
            return "아침";
        }
        if (hour < 18) {
            return "오후";
        }
        if (hour < 22) {
            return "저녁";
        }

        return "밤";
    }
}
