package com.fitset.user.usecase;

import com.fitset._common.exception.custom.FitsetClientErrorException;
import com.fitset._common.exception.errorcode.ClientErrorCode;
import com.fitset.user.domain.BodyWeightHistory;
import com.fitset.user.domain.Gender;
import com.fitset.user.domain.Level;
import com.fitset.user.domain.UserProfile;
import com.fitset.user.domain.WorkoutGoal;
import com.fitset.user.repository.BodyWeightHistoryRepository;
import com.fitset.user.repository.UserProfileRepository;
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

        public UserProfile toUserProfile() {
            return new UserProfile(
                    loginUserId, nickname, profileImageUrl, gender, birthDate, height, workoutGoal, level);
        }

        public BodyWeightHistory toBodyWeightHistory(Instant measuredAt) {
            return new BodyWeightHistory(loginUserId, weight, measuredAt);
        }
    }

    public record Output(
            UUID profileId
    ) {
    }

    public Output execute(Input input) {
        if (userProfileRepository.existsByUserId(input.loginUserId())) {
            throw new FitsetClientErrorException(ClientErrorCode.PROFILE_ALREADY_EXISTS);
        }
        bodyWeightHistoryRepository.save(input.toBodyWeightHistory(Instant.now()));

        return new Output(userProfileRepository.save(input.toUserProfile()).getId());
    }
}
