package com.fitset.user.dto;

import jakarta.validation.constraints.NotNull;
import java.util.List;
import java.util.UUID;

public record UpdateAvoidedMusclesRequest(
        @NotNull List<UUID> muscleIds
) {

    // 같은 근육을 두 번 보내도 한 번만 설정된다. (user_id, muscle_id) 유니크 제약을 요청 경계에서 지킨다.
    public List<UUID> distinctMuscleIds() {
        return muscleIds.stream().distinct().toList();
    }
}
