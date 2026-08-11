package com.fitset.user.service;

import com.fitset.common.exception.BusinessException;
import com.fitset.common.exception.ErrorCode;
import com.fitset.common.support.InternalPeriod;
import com.fitset.exercise.domain.Muscle;
import com.fitset.exercise.repository.MuscleRepository;
import com.fitset.user.domain.BodyWeightLog;
import com.fitset.user.domain.UserAvoidedMuscle;
import com.fitset.user.domain.UserProfile;
import com.fitset.user.dto.InternalBodyWeightResponse;
import com.fitset.user.dto.InternalUserProfileResponse;
import com.fitset.user.repository.BodyWeightLogRepository;
import com.fitset.user.repository.UserAvoidedMuscleRepository;
import com.fitset.user.repository.UserProfileRepository;
import com.fitset.user.repository.UserRepository;
import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.Comparator;
import java.util.List;
import java.util.UUID;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.Limit;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
@RequiredArgsConstructor
@Transactional(readOnly = true)
public class InternalUserService {

    private static final int BODY_WEIGHT_DEFAULT_LIMIT = 365;
    private static final int BODY_WEIGHT_MAX_LIMIT = 1000;

    private final UserRepository userRepository;
    private final UserProfileRepository userProfileRepository;
    private final UserAvoidedMuscleRepository userAvoidedMuscleRepository;
    private final BodyWeightLogRepository bodyWeightLogRepository;
    private final MuscleRepository muscleRepository;

    public InternalUserProfileResponse getProfile(UUID userId) {
        verifyUserExists(userId);
        BigDecimal latestWeightKg = bodyWeightLogRepository.findFirstByUserIdOrderByMeasuredAtDesc(userId)
                .map(BodyWeightLog::getWeightKg)
                .orElse(null);
        List<String> avoidBodyParts = findAvoidedMuscleSlugs(userId);
        return InternalUserProfileResponse.of(findProfile(userId), latestWeightKg, avoidBodyParts);
    }

    public List<InternalBodyWeightResponse> getBodyWeights(UUID userId, LocalDate from, LocalDate to, Integer limit) {
        verifyUserExists(userId);
        InternalPeriod period =
                InternalPeriod.of(from, to, limit, BODY_WEIGHT_DEFAULT_LIMIT, BODY_WEIGHT_MAX_LIMIT);

        // limit 을 최신순으로 자른 뒤라, 차트 x축 순서에 맞춰 오름차순으로 되돌린다.
        return bodyWeightLogRepository
                .findAllByUserIdAndMeasuredAtGreaterThanEqualAndMeasuredAtLessThanOrderByMeasuredAtDesc(
                        userId, period.fromInclusive(), period.toExclusive(), Limit.of(period.limit()))
                .stream()
                .sorted(Comparator.comparing(BodyWeightLog::getMeasuredAt))
                .map(InternalBodyWeightResponse::from)
                .toList();
    }

    private List<String> findAvoidedMuscleSlugs(UUID userId) {
        List<UUID> muscleIds = userAvoidedMuscleRepository.findAllByUserId(userId).stream()
                .map(UserAvoidedMuscle::getMuscleId)
                .toList();

        return muscleRepository.findAllByIdIn(muscleIds).stream()
                .map(Muscle::getSlug)
                .sorted()
                .toList();
    }

    private UserProfile findProfile(UUID userId) {
        return userProfileRepository.findByUserId(userId)
                .orElseThrow(() -> new BusinessException(ErrorCode.PROFILE_NOT_FOUND));
    }

    private void verifyUserExists(UUID userId) {
        if (!userRepository.existsById(userId)) {
            throw new BusinessException(ErrorCode.USER_NOT_FOUND);
        }
    }
}
