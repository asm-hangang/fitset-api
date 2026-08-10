package com.fitset.exercise.dto;

import com.fitset.exercise.domain.ExerciseType;
import java.util.UUID;

/** 다른 도메인이 응답에 종목을 실을 때 쓰는 값. 엔티티를 넘기면 쓰지도 않는 instructions(JSON) 까지 딸려간다. */
public record ExerciseSummary(UUID id, String slug, String name, ExerciseType exerciseType) {
}
