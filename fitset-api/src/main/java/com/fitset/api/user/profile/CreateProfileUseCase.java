package com.fitset.api.user.profile;

import com.fitset.core.domain.common.exception.custom.FitsetClientErrorException;
import com.fitset.core.domain.common.exception.errorcode.ClientErrorCode;
import com.fitset.core.domain.user.body.BodyWeightHistory;
import com.fitset.core.domain.user.body.BodyWeightHistoryRepository;
import com.fitset.core.domain.user.profile.Gender;
import com.fitset.core.domain.user.profile.Level;
import com.fitset.core.domain.user.profile.UserProfile;
import com.fitset.core.domain.user.profile.UserProfileRepository;
import com.fitset.core.domain.user.profile.WorkoutGoal;
import java.math.BigDecimal;
import java.time.Instant;
import java.time.LocalDate;
import java.util.UUID;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

@Component
@RequiredArgsConstructor
@Transactional
public class CreateProfileUseCase {

    private final UserProfileRepository userProfileRepository;
    private final BodyWeightHistoryRepository bodyWeightHistoryRepository;

    public record Input(
            UUID loginUserId,
            String nickname,
            String profileImageUrl,
            Gender gender,
            LocalDate birthDate,
            BigDecimal height,
            BigDecimal weight,
            WorkoutGoal workoutGoal,
            Level level
    ) {
    }

    public record Output(
            UUID profileId
    ) {
    }

    public Output execute(Input input) {
        if (userProfileRepository.existsByUserId(input.loginUserId())) {
            throw new FitsetClientErrorException(ClientErrorCode.PROFILE_ALREADY_EXISTS);
        }
        bodyWeightHistoryRepository.save(new BodyWeightHistory(input.loginUserId(), input.weight(), Instant.now()));

        UserProfile profile = userProfileRepository.save(new UserProfile(
                input.loginUserId(),
                input.nickname(),
                input.profileImageUrl(),
                input.gender(),
                input.birthDate(),
                input.height(),
                input.workoutGoal(),
                input.level()));

        return new Output(profile.getId());
    }
}
