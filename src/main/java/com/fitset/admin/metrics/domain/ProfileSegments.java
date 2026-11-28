package com.fitset.admin.metrics.domain;

import static java.util.stream.Collectors.groupingBy;
import static java.util.stream.Collectors.summingLong;

import java.time.LocalDate;
import java.util.EnumMap;
import java.util.List;
import java.util.Map;
import java.util.TreeMap;
import java.util.function.Function;

public record ProfileSegments(List<ProfileSegment> values) {

    private static final int DECADE = 10;

    public ProfileSegments {
        values = List.copyOf(values);
    }

    public long userCount() {
        return values.stream().mapToLong(ProfileSegment::userCount).sum();
    }

    public <E extends Enum<E>> Map<E, Long> countBy(Class<E> type, Function<ProfileSegment, E> classifier) {
        Map<E, Long> counts = new EnumMap<>(type);
        for (E value : type.getEnumConstants()) {
            counts.put(value, 0L);
        }
        values.forEach(segment -> counts.merge(classifier.apply(segment), segment.userCount(), Long::sum));
        return counts;
    }

    public Map<Integer, Long> countByAgeGroup(LocalDate today) {
        return values.stream()
                .collect(groupingBy(
                        segment -> (today.getYear() - segment.birthYear()) / DECADE * DECADE,
                        TreeMap::new,
                        summingLong(ProfileSegment::userCount)));
    }
}
