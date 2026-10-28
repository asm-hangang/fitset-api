package com.fitset.api.user.usecase;

import com.fitset.core.domain.user.Gender;
import com.fitset.core.domain.user.Level;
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
@Transactional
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

    public void execute(Input input) {
        userProfileRepository.getMyProfile(input.loginUserId()).apply(
                input.nickname(),
                input.profileImageUrl(),
                input.gender(),
                input.birthDate(),
                input.height(),
                input.workoutGoal(),
                input.level());
    }
}
