package com.fitset.core.user.service;

import com.fitset.core.user.domain.BodyWeightHistory;
import com.fitset.core.user.domain.Nickname;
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
import com.fitset.global.common.PageQuery;
import java.time.Instant;
import java.util.Collection;
import java.util.List;
import java.util.UUID;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.jspecify.annotations.Nullable;
import org.springframework.context.ApplicationEventPublisher;
import org.springframework.data.domain.Slice;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Slf4j
@Service
@RequiredArgsConstructor
public class ProfileService {

    private final UserProfileRepository userProfileRepository;
    private final BodyWeightHistoryRepository bodyWeightHistoryRepository;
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
    public UserProfile getMyProfile(UUID loginUserId) {
        return userProfileRepository.getMyProfile(loginUserId);
    }

    @Transactional(readOnly = true)
    public UserProfile getByUserId(UUID userId) {
        return userProfileRepository.getByUserId(userId);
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
    public void verifyMyProfileExists(UUID loginUserId) {
        userProfileRepository.verifyMyProfileExists(loginUserId);
    }

    @Transactional(readOnly = true)
    public void verifyExistsByUserId(UUID userId) {
        userProfileRepository.verifyExistsByUserId(userId);
    }

    @Transactional(readOnly = true)
    public Slice<UserProfile> findPageByNicknameStartingWith(
            String nickname, UUID excludedUserId, Collection<UUID> unreachableUserIds, PageQuery pageQuery) {
        return userProfileRepository.findPageByNicknameStartingWith(
                nickname, excludedUserId, unreachableUserIds, pageQuery.toPageRequest());
    }

    @Transactional(readOnly = true)
    public Slice<UserProfile> findRecommendedPage(Collection<UUID> excludedUserIds, PageQuery pageQuery) {
        return userProfileRepository.findRecommendedPage(excludedUserIds, pageQuery.toPageRequest());
    }

    @Transactional
    public void addFollowerCount(UUID userId, long delta) {
        userProfileRepository.addFollowerCount(userId, delta);
    }

    @Transactional
    public void subtractFollowerCountOfFolloweesOf(UUID followerId) {
        userProfileRepository.subtractFollowerCountOfFolloweesOf(followerId);
    }

    @Transactional
    public void reconcileFollowerCounts() {
        int reconciledCount = userProfileRepository.reconcileFollowerCounts();
        if (reconciledCount > 0) {
            log.warn("팔로워 수가 follow 와 어긋난 프로필 {}개를 맞췄다", reconciledCount);
        }
    }

    @Transactional(readOnly = true)
    public boolean existsByUserId(UUID userId) {
        return userProfileRepository.existsByUserId(userId);
    }

    @Transactional(readOnly = true)
    public boolean isNicknameTakenByOther(Nickname nickname, UUID userId) {
        return userProfileRepository.existsByNicknameAndUserIdNot(nickname, userId);
    }

    @Transactional
    public CreateUserProfileResponse createProfile(UUID loginUserId, CreateUserProfileRequest request) {
        userProfileRepository.verifyMyProfileNotExists(loginUserId);
        Nickname nickname = request.toNickname();
        userProfileRepository.verifyNicknameNotTaken(nickname, loginUserId);

        bodyWeightHistoryRepository.save(new BodyWeightHistory(loginUserId, request.weight(), Instant.now()));
        UserProfile newProfile = request.toProfile(loginUserId);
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
        userProfileRepository.verifyNicknameNotTaken(nickname, loginUserId);
        UserProfile profile = userProfileRepository.getMyProfile(loginUserId);

        profile.apply(
                nickname,
                request.toProfileImageUrl(),
                request.gender(),
                request.birthDate(),
                request.height(),
                request.workoutGoal(),
                request.level());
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
