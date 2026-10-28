package com.fitset.api.user.profile;

import com.fitset.core.domain.user.Gender;
import com.fitset.core.domain.user.Level;
import com.fitset.core.domain.user.UserProfile;
import com.fitset.core.domain.user.WorkoutGoal;
import com.fitset.core.domain.user.repository.UserProfileRepository;
import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.UUID;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

@Component
@RequiredArgsConstructor
@Transactional(readOnly = true)
public class GetProfileUseCase {

    private final UserProfileRepository userProfileRepository;

    public record Input(
            UUID loginUserId
    ) {
    }

    public record Output(
            UUID id,
            String nickname,
            String profileImageUrl,
            Gender gender,
            LocalDate birthDate,
            BigDecimal height,
            WorkoutGoal workoutGoal,
            Level level
    ) {
    }

    public Output execute(Input input) {
        UserProfile profile = userProfileRepository.getMyProfile(input.loginUserId());

        return new Output(
                profile.getId(),
                profile.getNickname(),
                profile.getProfileImageUrl(),
                profile.getGender(),
                profile.getBirthDate(),
                profile.getHeight(),
                profile.getWorkoutGoal(),
                profile.getLevel());
    }
}
