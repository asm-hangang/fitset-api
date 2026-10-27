package com.fitset.user.usecase;

import com.fitset.user.domain.Gender;
import com.fitset.user.domain.Level;
import com.fitset.user.domain.UserProfile;
import com.fitset.user.domain.WorkoutGoal;
import com.fitset.user.service.UserProfileService;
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

    private final UserProfileService userProfileService;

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

        static Output of(UserProfile profile) {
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

    public Output execute(Input input) {
        return Output.of(userProfileService.getProfile(input.loginUserId()));
    }
}
