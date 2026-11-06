package com.fitset.domain.auth.account;

import com.fitset.domain.auth.consent.UserConsentRepository;
import com.fitset.domain.auth.token.AppleToken;
import com.fitset.domain.auth.token.AppleTokenRepository;
import com.fitset.domain.auth.token.RefreshTokenRepository;
import com.fitset.domain.notification.NotificationRepository;
import com.fitset.domain.notification.PushTokenRepository;
import com.fitset.domain.social.block.BlockRepository;
import com.fitset.domain.social.comment.FeedCommentLikeRepository;
import com.fitset.domain.social.comment.FeedCommentRepository;
import com.fitset.domain.social.feed.domain.FeedChangedEvent;
import com.fitset.domain.social.feed.domain.FeedReaction;
import com.fitset.domain.social.feed.domain.FeedReactionChangedEvent;
import com.fitset.domain.social.feed.repository.FeedLikeRepository;
import com.fitset.domain.social.feed.repository.FeedRepository;
import com.fitset.domain.social.follow.FollowRepository;
import com.fitset.domain.training.routine.RoutineRepository;
import com.fitset.domain.training.workout.domain.WorkoutChangedEvent;
import com.fitset.domain.training.workout.repository.WorkoutHeartRateRepository;
import com.fitset.domain.training.workout.repository.WorkoutRepository;
import com.fitset.domain.user.body.BodyWeightHistoryRepository;
import com.fitset.domain.user.option.UserAvoidedMuscleRepository;
import com.fitset.domain.user.option.UserSettingRepository;
import com.fitset.domain.user.profile.UserProfileChangedEvent;
import com.fitset.domain.user.profile.UserProfileRepository;
import com.fitset.global.infra.oauth.AppleTokenClient;
import com.fitset.global.infra.oauth.KakaoUnlinkClient;
import java.util.List;
import java.util.Optional;
import java.util.UUID;
import java.util.stream.Stream;
import lombok.RequiredArgsConstructor;
import org.springframework.context.ApplicationEventPublisher;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
@RequiredArgsConstructor
public class WithdrawalService {

    private final NotificationRepository notificationRepository;
    private final FeedCommentLikeRepository feedCommentLikeRepository;
    private final FeedCommentRepository feedCommentRepository;
    private final FeedLikeRepository feedLikeRepository;
    private final FollowRepository followRepository;
    private final BlockRepository blockRepository;
    private final FeedRepository feedRepository;
    private final WorkoutHeartRateRepository workoutHeartRateRepository;
    private final WorkoutRepository workoutRepository;
    private final RoutineRepository routineRepository;
    private final BodyWeightHistoryRepository bodyWeightHistoryRepository;
    private final UserAvoidedMuscleRepository userAvoidedMuscleRepository;
    private final UserSettingRepository userSettingRepository;
    private final UserProfileRepository userProfileRepository;
    private final PushTokenRepository pushTokenRepository;
    private final RefreshTokenRepository refreshTokenRepository;
    private final AppleTokenRepository appleTokenRepository;
    private final UserConsentRepository userConsentRepository;
    private final UserRepository userRepository;
    private final KakaoUnlinkClient kakaoUnlinkClient;
    private final AppleTokenClient appleTokenClient;
    private final ApplicationEventPublisher eventPublisher;

    @Transactional
    public void withdraw(UUID loginUserId) {
        Optional<SocialUser> user = userRepository.findById(loginUserId);
        Optional<AppleToken> appleToken = appleTokenRepository.findByUserId(loginUserId);

        List<UUID> feedIds = feedRepository.findIdsByUserId(loginUserId);
        List<FeedReactionChangedEvent> withdrawnReactions = reactionsOf(loginUserId);

        deleteAllDataOf(loginUserId);
        eventPublisher.publishEvent(new FeedChangedEvent(feedIds));
        eventPublisher.publishEvent(new UserProfileChangedEvent(loginUserId));
        eventPublisher.publishEvent(new WorkoutChangedEvent(loginUserId));
        withdrawnReactions.forEach(eventPublisher::publishEvent);

        user.ifPresent(this::unlinkIfKakao);
        appleToken.ifPresent(token -> appleTokenClient.revoke(token.getRefreshToken()));
    }

    private void deleteAllDataOf(UUID userId) {
        notificationRepository.deleteAllInvolvingUser(userId);
        feedCommentLikeRepository.deleteAllInvolvingUser(userId);
        feedCommentRepository.deleteAllInvolvingUser(userId);
        feedLikeRepository.deleteAllInvolvingUser(userId);
        userProfileRepository.subtractFollowerCountOfFolloweesOf(userId);
        followRepository.deleteAllInvolvingUser(userId);
        blockRepository.deleteAllInvolvingUser(userId);
        feedRepository.deleteAllByUserId(userId);
        workoutHeartRateRepository.deleteAllByUserId(userId);
        workoutRepository.deleteAllByUserId(userId);
        routineRepository.deleteAllByUserId(userId);
        bodyWeightHistoryRepository.deleteAllByUserId(userId);
        userAvoidedMuscleRepository.deleteAllByUserId(userId);
        userSettingRepository.deleteByUserId(userId);
        userProfileRepository.deleteByUserId(userId);
        pushTokenRepository.deleteAllByUserId(userId);
        refreshTokenRepository.deleteByUserId(userId);
        appleTokenRepository.deleteByUserId(userId);
        userConsentRepository.deleteAllByUserId(userId);
        userRepository.deleteById(userId);
    }

    private List<FeedReactionChangedEvent> reactionsOf(UUID userId) {
        return Stream.concat(
                        feedLikeRepository.findFeedIdsLikedBy(userId).stream()
                                .map(feedId -> new FeedReactionChangedEvent(feedId, FeedReaction.LIKE, -1)),
                        feedCommentRepository.countAllByUserIdGroupByFeedId(userId).stream()
                                .map(count -> new FeedReactionChangedEvent(count.feedId(), FeedReaction.COMMENT, -count.count())))
                .toList();
    }

    private void unlinkIfKakao(SocialUser user) {
        if (user.getProvider() == AuthProvider.KAKAO) {
            kakaoUnlinkClient.unlink(user.getProviderUserId());
        }
    }
}
