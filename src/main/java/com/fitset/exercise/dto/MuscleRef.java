package com.fitset.exercise.dto;

import com.fitset.exercise.domain.Muscle;
import java.util.UUID;

/**
 * 종목에 포함되는 근육 참조. 마스터 응답과 달리 {@code id}·{@code name}만 노출한다.
 */
public record MuscleRef(UUID id, String name) {

    public static MuscleRef from(Muscle muscle) {
        return new MuscleRef(muscle.getId(), muscle.getName());
    }
}
