package com.fitset.api.user.profile;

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

    @Transactional
    public Output execute(Input input) {
        userProfileRepository.verifyMyProfileNotExists(input.loginUserId());

        bodyWeightHistoryRepository.save(new BodyWeightHistory(input.loginUserId(), input.weight(), Instant.now()));
        UserProfile newProfile = toProfile(input);
        UserProfile profile = userProfileRepository.save(newProfile);

        return new Output(profile.getId());
    }

    private UserProfile toProfile(Input input) {
        return new UserProfile(
                input.loginUserId(),
                input.nickname(),
                input.profileImageUrl(),
                input.gender(),
                input.birthDate(),
                input.height(),
                input.workoutGoal(),
                input.level());
    }
}
