package com.fitset.core.user.service;

import com.fitset.core.user.domain.BodyWeightHistory;
import com.fitset.core.user.domain.Nickname;
import com.fitset.core.user.domain.NicknameOccupancy;
import com.fitset.core.user.domain.UserProfile;
import com.fitset.core.user.dto.CreateUserProfileRequest;
import com.fitset.core.user.dto.CreateUserProfileResponse;
import com.fitset.core.user.dto.UpdateUserProfileRequest;
import com.fitset.core.user.dto.UserProfileResponse;
import com.fitset.core.user.event.UserProfileChangedEvent;
import com.fitset.core.user.event.UserProfileCreatedEvent;
import com.fitset.core.user.infra.SlackSignupNotifier;
import com.fitset.core.user.repository.BodyWeightHistoryRepository;
import com.fitset.core.user.repository.UserAvoidedMuscleRepository;
import com.fitset.core.user.repository.UserProfileRepository;
import com.fitset.core.user.repository.UserSettingRepository;
import com.fitset.global.exception.FitsetClientErrorException;
import com.fitset.global.exception.code.ClientErrorCode;
import java.time.Clock;
import java.time.Instant;
import java.time.LocalDate;
import java.util.Collection;
import java.util.List;
import java.util.UUID;
import lombok.RequiredArgsConstructor;
import org.jspecify.annotations.Nullable;
import org.springframework.context.ApplicationEventPublisher;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
@RequiredArgsConstructor
public class ProfileService {

    private final Clock clock;

    private final UserProfileRepository userProfileRepository;
    private final BodyWeightHistoryRepository bodyWeightHistoryRepository;
    private final ApplicationEventPublisher eventPublisher;
    private final SlackSignupNotifier slackSignupNotifier;
    private final UserAvoidedMuscleRepository userAvoidedMuscleRepository;
    private final UserSettingRepository userSettingRepository;

    @Transactional(readOnly = true)
    public UserProfileResponse getProfile(UUID loginUserId) {
        UserProfile profile = getMyProfile(loginUserId);

        return UserProfileResponse.from(profile);
    }

    @Transactional(readOnly = true)
    public UserProfile getByUserId(UUID userId) {
        return requireUserProfile(userId);
    }

    @Transactional(readOnly = true)
    public @Nullable UserProfile findByUserId(UUID userId) {
        return userProfileRepository.findByUserId(userId).orElse(null);
    }

    @Transactional(readOnly = true)
    public List<UserProfile> getProfilesByUserIds(Collection<UUID> userIds) {
        return userProfileRepository.findAllByUserIdIn(userIds);
    }

    @Transactional(readOnly = true)
    public boolean existsByUserId(UUID userId) {
        return userProfileRepository.existsByUserId(userId);
    }

    @Transactional(readOnly = true)
    public NicknameOccupancy nicknameOwnership(Nickname nickname) {
        return new NicknameOccupancy(
                userProfileRepository.findOwnerIdByNickname(nickname).orElse(null));
    }

    @Transactional
    public CreateUserProfileResponse createProfile(UUID loginUserId, CreateUserProfileRequest request) {
        verifyMyProfileNotExists(loginUserId);
        Nickname nickname = request.toNickname();
        verifyNicknameNotTaken(nickname, loginUserId);

        Instant now = clock.instant();
        bodyWeightHistoryRepository.save(BodyWeightHistory.measuredNow(loginUserId, request.weight(), now));
        UserProfile newProfile = request.toProfile(loginUserId, nickname, LocalDate.ofInstant(now, clock.getZone()));
        UserProfile profile = userProfileRepository.save(newProfile);
        eventPublisher.publishEvent(new UserProfileCreatedEvent(nickname.getValue()));

        return CreateUserProfileResponse.from(profile);
    }

    public void notifySignedUp(String nickname) {
        slackSignupNotifier.notify(nickname);
    }

    @Transactional
    public void updateProfile(UUID loginUserId, UpdateUserProfileRequest request) {
        Nickname nickname = request.toNickname();
        verifyNicknameNotTaken(nickname, loginUserId);
        UserProfile profile = getMyProfile(loginUserId);

        profile.updateProfile(request.toDetails(nickname), LocalDate.now(clock));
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

    private UserProfile requireUserProfile(UUID userId) {
        return userProfileRepository
                .findByUserId(userId)
                .orElseThrow(() -> new FitsetClientErrorException(ClientErrorCode.USER_NOT_FOUND));
    }

    private UserProfile getMyProfile(UUID loginUserId) {
        return userProfileRepository
                .findByUserId(loginUserId)
                .orElseThrow(() -> new FitsetClientErrorException(ClientErrorCode.PROFILE_NOT_FOUND));
    }

    private void verifyNicknameNotTaken(Nickname nickname, UUID loginUserId) {
        nicknameOwnership(nickname).verifyAvailableTo(loginUserId);
    }

    private void verifyMyProfileNotExists(UUID loginUserId) {
        if (userProfileRepository.existsByUserId(loginUserId)) {
            throw new FitsetClientErrorException(ClientErrorCode.PROFILE_ALREADY_EXISTS);
        }
    }
}
