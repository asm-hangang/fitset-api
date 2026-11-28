package com.fitset.admin.metrics.domain;

import static java.util.stream.Collectors.toMap;

import java.time.LocalDate;
import java.util.List;
import java.util.Map;

public record DailyCounts(Map<LocalDate, Long> countByDate) {

    public DailyCounts {
        countByDate = Map.copyOf(countByDate);
    }

    public static DailyCounts of(List<DailyCount> counts) {
        return new DailyCounts(counts.stream().collect(toMap(DailyCount::date, DailyCount::count)));
    }

    public long countOn(LocalDate date) {
        return countByDate.getOrDefault(date, 0L);
    }

    public long sumIn(MetricsPeriod period) {
        return countByDate.entrySet().stream()
                .filter(entry -> period.contains(entry.getKey()))
                .mapToLong(Map.Entry::getValue)
                .sum();
    }
}
