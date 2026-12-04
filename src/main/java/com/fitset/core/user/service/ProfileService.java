package com.fitset.core.user.service;

import com.fitset.core.user.domain.BodyWeightHistory;
import com.fitset.core.user.domain.Nickname;
import com.fitset.core.user.domain.UserProfile;
import com.fitset.core.user.dto.CreateUserProfileRequest;
import com.fitset.core.user.dto.CreateUserProfileResponse;
import com.fitset.core.user.dto.NicknameAvailabilityResponse;
import com.fitset.core.user.dto.UpdateUserProfileRequest;
import com.fitset.core.user.dto.UserProfileResponse;
import com.fitset.core.user.event.UserProfileChangedEvent;
import com.fitset.core.user.event.UserProfileCreatedEvent;
import com.fitset.core.user.infra.SlackSignupNotifier;
import com.fitset.core.user.repository.BodyWeightHistoryRepository;
import com.fitset.core.user.repository.NicknameReservationRedisRepository;
import com.fitset.core.user.repository.UserAvoidedMuscleRepository;
import com.fitset.core.user.repository.UserProfileRepository;
import com.fitset.core.user.repository.UserSettingRepository;
import java.time.Instant;
import java.util.UUID;
import lombok.RequiredArgsConstructor;
import org.springframework.context.ApplicationEventPublisher;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
@RequiredArgsConstructor
public class ProfileService {

    private final UserProfileRepository userProfileRepository;
    private final BodyWeightHistoryRepository bodyWeightHistoryRepository;
    private final NicknameReservationRedisRepository nicknameReservationRedisRepository;
    private final ApplicationEventPublisher eventPublisher;
    private final SlackSignupNotifier slackSignupNotifier;
    private final UserAvoidedMuscleRepository userAvoidedMuscleRepository;
    private final UserSettingRepository userSettingRepository;

    @Transactional(readOnly = true)
    public UserProfileResponse getProfile(UUID loginUserId) {
        UserProfile profile = userProfileRepository.getMyProfile(loginUserId);

        return UserProfileResponse.from(profile);
    }

    @Transactional(readOnly = true)
    public boolean existsByUserId(UUID userId) {
        return userProfileRepository.existsByUserId(userId);
    }

    @Transactional(readOnly = true)
    public NicknameAvailabilityResponse getNicknameAvailability(UUID loginUserId, String nickname) {
        Nickname candidate = new Nickname(nickname);
        boolean taken = userProfileRepository.existsByNicknameAndUserIdNot(candidate, loginUserId)
                || nicknameReservationRedisRepository.existsByNicknameAndUserIdNot(candidate, loginUserId);
        if (taken) {
            return NicknameAvailabilityResponse.of(false);
        }

        nicknameReservationRedisRepository.reserve(candidate, loginUserId);

        return NicknameAvailabilityResponse.of(true);
    }

    @Transactional
    public CreateUserProfileResponse createProfile(UUID loginUserId, CreateUserProfileRequest request) {
        userProfileRepository.verifyMyProfileNotExists(loginUserId);
        Nickname nickname = request.toNickname();
        userProfileRepository.verifyNicknameNotTaken(nickname, loginUserId);
        nicknameReservationRedisRepository.verifyNotReservedByOther(nickname, loginUserId);

        bodyWeightHistoryRepository.save(new BodyWeightHistory(loginUserId, request.weight(), Instant.now()));
        UserProfile newProfile = request.toProfile(loginUserId);
        UserProfile profile = userProfileRepository.save(newProfile);
        nicknameReservationRedisRepository.release(nickname);
        eventPublisher.publishEvent(new UserProfileCreatedEvent(nickname.getValue()));

        return CreateUserProfileResponse.from(profile);
    }

    public void notifySignedUp(String nickname) {
        slackSignupNotifier.notify(nickname);
    }

    @Transactional
    public void updateProfile(UUID loginUserId, UpdateUserProfileRequest request) {
        Nickname nickname = request.toNickname();
        userProfileRepository.verifyNicknameNotTaken(nickname, loginUserId);
        nicknameReservationRedisRepository.verifyNotReservedByOther(nickname, loginUserId);
        UserProfile profile = userProfileRepository.getMyProfile(loginUserId);

        profile.apply(
                nickname,
                request.toProfileImageUrl(),
                request.gender(),
                request.birthDate(),
                request.height(),
                request.workoutGoal(),
                request.level());
        nicknameReservationRedisRepository.release(nickname);
        eventPublisher.publishEvent(new UserProfileChangedEvent(loginUserId));
    }

    @Transactional
    public void deleteAllOf(UUID userId) {
        bodyWeightHistoryRepository.deleteAllByUserId(userId);
        userAvoidedMuscleRepository.deleteAllByUserId(userId);
        userSettingRepository.deleteByUserId(userId);
        userProfileRepository.deleteByUserId(userId);
        eventPublisher.publishEvent(new UserProfileChangedEvent(userId));
    }
}
