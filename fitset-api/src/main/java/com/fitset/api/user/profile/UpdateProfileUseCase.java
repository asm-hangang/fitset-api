package com.fitset.api.user.profile;

import com.fitset.core.domain.user.profile.Gender;
import com.fitset.core.domain.user.profile.Level;
import com.fitset.core.domain.user.profile.UserProfile;
import com.fitset.core.domain.user.profile.UserProfileRepository;
import com.fitset.core.domain.user.profile.WorkoutGoal;
import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.UUID;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

@Component
@RequiredArgsConstructor
public class UpdateProfileUseCase {

    private final UserProfileRepository userProfileRepository;

    public record Input(
            UUID loginUserId,
            String nickname,
            String profileImageUrl,
            Gender gender,
            LocalDate birthDate,
            BigDecimal height,
            WorkoutGoal workoutGoal,
            Level level
    ) {
    }

    @Transactional
    public void execute(Input input) {
        UserProfile profile = userProfileRepository.getMyProfile(input.loginUserId());

        profile.apply(
                input.nickname(),
                input.profileImageUrl(),
                input.gender(),
                input.birthDate(),
                input.height(),
                input.workoutGoal(),
                input.level());
    }
}
