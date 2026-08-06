package com.fitset.internal.service;

import com.fitset.exercise.domain.Muscle;
import com.fitset.internal.dto.InternalBodyWeightResponse;
import com.fitset.internal.dto.InternalUserProfileResponse;
import com.fitset.user.domain.BodyWeightLog;
import com.fitset.user.domain.UserAvoidedMuscle;
import com.fitset.user.service.BodyWeightLogService;
import com.fitset.user.service.UserAvoidedMuscleService;
import com.fitset.user.service.UserProfileService;
import com.fitset.user.service.UserService;
import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.Comparator;
import java.util.List;
import java.util.UUID;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
@RequiredArgsConstructor
@Transactional(readOnly = true)
public class InternalUserService {

    private static final int BODY_WEIGHT_DEFAULT_LIMIT = 365;
    private static final int BODY_WEIGHT_MAX_LIMIT = 1000;

    private final UserService userService;
    private final UserProfileService userProfileService;
    private final UserAvoidedMuscleService userAvoidedMuscleService;
    private final BodyWeightLogService bodyWeightLogService;

    public InternalUserProfileResponse getProfile(UUID userId) {
        userService.verifyUserExists(userId);
        BigDecimal latestWeightKg = bodyWeightLogService.getLatestLogEntity(userId)
                .map(BodyWeightLog::getWeightKg)
                .orElse(null);
        List<String> avoidBodyParts = userAvoidedMuscleService.getAvoidedMuscleEntities(userId).stream()
                .map(UserAvoidedMuscle::getMuscle)
                .map(Muscle::getSlug)
                .sorted()
                .toList();
        return InternalUserProfileResponse.of(
                userProfileService.getProfileEntity(userId), latestWeightKg, avoidBodyParts);
    }

    public List<InternalBodyWeightResponse> getBodyWeights(UUID userId, LocalDate from, LocalDate to, Integer limit) {
        userService.verifyUserExists(userId);
        InternalPeriod period =
                InternalPeriod.of(from, to, limit, BODY_WEIGHT_DEFAULT_LIMIT, BODY_WEIGHT_MAX_LIMIT);

        // limit 을 최신순으로 자른 뒤라, 차트 x축 순서에 맞춰 오름차순으로 되돌린다.
        return bodyWeightLogService
                .getLogEntities(userId, period.fromInclusive(), period.toExclusive(), period.limit()).stream()
                .sorted(Comparator.comparing(BodyWeightLog::getMeasuredAt))
                .map(InternalBodyWeightResponse::from)
                .toList();
    }
}
