package com.fitset.social.service;

import com.fitset._common.dto.PageQuery;
import com.fitset._common.dto.PaginationResponse;
import com.fitset._common.exception.custom.FitsetClientErrorException;
import com.fitset._common.exception.errorcode.ClientErrorCode;
import com.fitset.notification.domain.Notification;
import com.fitset.notification.repository.NotificationRepository;
import com.fitset.social.domain.Follow;
import com.fitset.social.dto.FollowUserResponse;
import com.fitset.social.repository.BlockRepository;
import com.fitset.social.repository.FollowRepository;
import com.fitset.user.domain.UserProfile;
import com.fitset.user.repository.UserProfileRepository;
import java.util.List;
import java.util.UUID;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.Slice;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
@RequiredArgsConstructor
@Transactional(readOnly = true)
public class FollowService {

    private final FollowRepository followRepository;
    private final BlockRepository blockRepository;
    private final UserProfileRepository userProfileRepository;
    private final NotificationRepository notificationRepository;

    public PaginationResponse<FollowUserResponse> getFollowers(UUID loginUserId, UUID userId, int page, int limit) {
        if (!userProfileRepository.existsByUserId(userId)) {
            throw new FitsetClientErrorException(ClientErrorCode.USER_NOT_FOUND);
        }
        Slice<Follow> found = followRepository.findFollowerPage(userId, PageQuery.of(page, limit).toPageRequest());
        List<UUID> followerIds = found.getContent().stream().map(Follow::getFollowerId).toList();

        return new PaginationResponse<>(
                FollowUserResponse.ofAll(
                        followerIds,
                        userProfileRepository.findAllByUserIdIn(followerIds),
                        followRepository.countFollowersByUserIdIn(followerIds),
                        followRepository.findFolloweeIdsFollowedBy(loginUserId, followerIds)),
                found.hasNext());
    }

    public PaginationResponse<FollowUserResponse> getFollowings(UUID loginUserId, UUID userId, int page, int limit) {
        if (!userProfileRepository.existsByUserId(userId)) {
            throw new FitsetClientErrorException(ClientErrorCode.USER_NOT_FOUND);
        }
        Slice<Follow> found = followRepository.findFollowingPage(userId, PageQuery.of(page, limit).toPageRequest());
        List<UUID> followeeIds = found.getContent().stream().map(Follow::getFolloweeId).toList();

        return new PaginationResponse<>(
                FollowUserResponse.ofAll(
                        followeeIds,
                        userProfileRepository.findAllByUserIdIn(followeeIds),
                        followRepository.countFollowersByUserIdIn(followeeIds),
                        followRepository.findFolloweeIdsFollowedBy(loginUserId, followeeIds)),
                found.hasNext());
    }

    public PaginationResponse<FollowUserResponse> getUsers(UUID loginUserId, String nickname, int page, int limit) {
        if (nickname.isBlank()) {
            throw new FitsetClientErrorException(ClientErrorCode.INVALID_REQUEST);
        }
        Slice<UserProfile> found = userProfileRepository.findPageByNicknameContaining(
                nickname.strip(), loginUserId, PageQuery.of(page, limit).toPageRequest());
        List<UUID> userIds = found.getContent().stream().map(UserProfile::getUserId).toList();

        return new PaginationResponse<>(
                FollowUserResponse.ofAll(
                        userIds,
                        found.getContent(),
                        followRepository.countFollowersByUserIdIn(userIds),
                        followRepository.findFolloweeIdsFollowedBy(loginUserId, userIds)),
                found.hasNext());
    }

    public PaginationResponse<FollowUserResponse> getRecommendedUsers(UUID loginUserId, int page, int limit) {
        Slice<UUID> found = followRepository.findRecommendedUserIds(
                loginUserId, PageQuery.of(page, limit).toPageRequest());

        return new PaginationResponse<>(
                FollowUserResponse.ofAll(
                        found.getContent(),
                        userProfileRepository.findAllByUserIdIn(found.getContent()),
                        followRepository.countFollowersByUserIdIn(found.getContent()),
                        List.of()),
                found.hasNext());
    }

    @Transactional
    public void createFollow(UUID loginUserId, UUID userId) {
        if (!userProfileRepository.existsByUserId(loginUserId)) {
            throw new FitsetClientErrorException(ClientErrorCode.PROFILE_NOT_FOUND);
        }
        if (!userProfileRepository.existsByUserId(userId) || blockRepository.existsBetween(loginUserId, userId)) {
            throw new FitsetClientErrorException(ClientErrorCode.USER_NOT_FOUND);
        }
        if (followRepository.existsByFollowerIdAndFolloweeId(loginUserId, userId)) {
            return;
        }

        Follow follow = followRepository.save(new Follow(loginUserId, userId));
        notificationRepository.save(Notification.follow(follow));
    }

    @Transactional
    public void deleteFollow(UUID loginUserId, UUID userId) {
        if (!userProfileRepository.existsByUserId(userId)) {
            throw new FitsetClientErrorException(ClientErrorCode.USER_NOT_FOUND);
        }

        followRepository.deleteByFollowerIdAndFolloweeId(loginUserId, userId);
    }
}
