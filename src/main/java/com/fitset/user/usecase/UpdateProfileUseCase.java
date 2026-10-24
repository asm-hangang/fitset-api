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
@Transactional
public class UpdateProfileUseCase {

    private final UserProfileService userProfileService;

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

        void applyTo(UserProfile profile) {
            profile.apply(nickname, profileImageUrl, gender, birthDate, height, workoutGoal, level);
        }
    }

    public void execute(Input input) {
        input.applyTo(userProfileService.getProfile(input.loginUserId()));
    }
}
