package com.fitset.domain.user.profile;

import com.fitset.api.dto.CreateUserProfileRequest;
import com.fitset.api.dto.CreateUserProfileResponse;
import com.fitset.api.dto.NicknameAvailabilityResponse;
import com.fitset.api.dto.UpdateUserProfileRequest;
import com.fitset.api.dto.UserProfileResponse;
import com.fitset.domain.user.body.BodyWeightHistory;
import com.fitset.domain.user.body.BodyWeightHistoryRepository;
import com.fitset.global.infra.slack.SlackSignupNotifier;
import java.time.Instant;
import java.util.UUID;
import lombok.RequiredArgsConstructor;
import org.springframework.context.ApplicationEventPublisher;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.transaction.event.TransactionalEventListener;

@Service
@RequiredArgsConstructor
public class ProfileService {

    private final UserProfileRepository userProfileRepository;
    private final BodyWeightHistoryRepository bodyWeightHistoryRepository;
    private final NicknameReservationRedisRepository nicknameReservationRedisRepository;
    private final ApplicationEventPublisher eventPublisher;
    private final SlackSignupNotifier slackSignupNotifier;

    @Transactional(readOnly = true)
    public UserProfileResponse getProfile(UUID loginUserId) {
        UserProfile profile = userProfileRepository.getMyProfile(loginUserId);

        return UserProfileResponse.from(profile);
    }

    @Transactional(readOnly = true)
    public NicknameAvailabilityResponse getNicknameAvailability(UUID loginUserId, String nickname) {
        Nickname candidate = new Nickname(nickname);
        if (isTaken(candidate, loginUserId)) {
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

    @TransactionalEventListener
    public void notifySignedUp(UserProfileCreatedEvent event) {
        slackSignupNotifier.notify(event.nickname());
    }

    @Transactional
    public void updateProfile(UUID loginUserId, UpdateUserProfileRequest request) {
        UserProfile profile = userProfileRepository.getMyProfile(loginUserId);
        Nickname nickname = request.toNickname();
        userProfileRepository.verifyNicknameNotTaken(nickname, loginUserId);
        nicknameReservationRedisRepository.verifyNotReservedByOther(nickname, loginUserId);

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

    private boolean isTaken(Nickname nickname, UUID loginUserId) {
        return userProfileRepository.existsByNicknameAndUserIdNot(nickname, loginUserId)
                || nicknameReservationRedisRepository.existsByNicknameAndUserIdNot(nickname, loginUserId);
    }
}
