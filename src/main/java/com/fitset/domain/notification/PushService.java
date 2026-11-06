package com.fitset.domain.notification;

import com.fitset.api.dto.RegisterPushTokenRequest;
import com.fitset.domain.exercise.ExerciseMuscleRepository;
import com.fitset.domain.exercise.ExerciseMuscles;
import com.fitset.domain.exercise.muscle.MuscleCategory;
import com.fitset.domain.exercise.muscle.MuscleCategoryRepository;
import com.fitset.domain.social.comment.FeedComment;
import com.fitset.domain.social.comment.FeedCommentRepository;
import com.fitset.domain.social.feed.repository.FeedRepository;
import com.fitset.domain.training.workout.domain.Workout;
import com.fitset.domain.training.workout.repository.WorkoutRepository;
import com.fitset.domain.user.option.UserSetting;
import com.fitset.domain.user.option.UserSettingRepository;
import com.fitset.domain.user.profile.UserProfile;
import com.fitset.domain.user.profile.UserProfileRepository;
import com.fitset.global.infra.firebase.FcmClient;
import java.util.List;
import java.util.Optional;
import java.util.UUID;
import lombok.RequiredArgsConstructor;
import org.jspecify.annotations.Nullable;
import org.springframework.scheduling.annotation.Async;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Propagation;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.transaction.event.TransactionalEventListener;

@Service
@RequiredArgsConstructor
public class PushService {

    private final UserSettingRepository userSettingRepository;
    private final PushTokenRepository pushTokenRepository;
    private final UserProfileRepository userProfileRepository;
    private final FeedRepository feedRepository;
    private final FeedCommentRepository feedCommentRepository;
    private final WorkoutRepository workoutRepository;
    private final ExerciseMuscleRepository exerciseMuscleRepository;
    private final MuscleCategoryRepository muscleCategoryRepository;
    private final FcmClient fcmClient;

    @Transactional
    public void registerPushToken(UUID loginUserId, RegisterPushTokenRequest request) {
        pushTokenRepository.findByToken(request.token()).ifPresentOrElse(
                pushToken -> pushToken.assignTo(loginUserId),
                () -> pushTokenRepository.save(request.toPushToken(loginUserId)));
    }

    @Async
    @TransactionalEventListener
    @Transactional(propagation = Propagation.REQUIRES_NEW)
    public void sendPushNotification(NotificationCreatedEvent event) {
        Notification notification = event.notification();
        UserSetting setting = userSettingRepository.findByUserId(notification.getRecipientId())
                .orElseGet(() -> UserSetting.defaultOf(notification.getRecipientId()));
        if (!setting.allowsPush(notification.getType())) {
            return;
        }

        List<PushToken> pushTokens = pushTokenRepository.findAllByUserId(notification.getRecipientId());
        List<String> tokens = tokenValuesOf(pushTokens);
        if (tokens.isEmpty()) {
            return;
        }

        UserProfile actor = userProfileRepository.getByUserId(notification.getActorId());
        FeedComment comment = commentOf(notification);
        Workout workout = workoutOf(notification);

        String workoutTitle = titleOf(workout);
        PushMessage message = PushMessage.of(notification, actor, idOf(workout), workoutTitle, comment);

        List<String> invalidTokens = fcmClient.send(tokens, message.title(), message.body(), message.data());

        pushTokenRepository.deleteAllByTokenIn(invalidTokens);
    }

    private List<String> tokenValuesOf(List<PushToken> pushTokens) {
        return pushTokens.stream().map(PushToken::getToken).toList();
    }

    private @Nullable FeedComment commentOf(Notification notification) {
        return Optional.ofNullable(notification.getCommentId())
                .flatMap(feedCommentRepository::findById)
                .orElse(null);
    }

    private @Nullable Workout workoutOf(Notification notification) {
        return Optional.ofNullable(notification.getFeedId())
                .flatMap(feedRepository::findById)
                .flatMap(feed -> workoutRepository.findById(feed.getWorkoutId()))
                .orElse(null);
    }

    private @Nullable UUID idOf(@Nullable Workout workout) {
        return workout == null ? null : workout.getId();
    }

    private @Nullable String titleOf(@Nullable Workout workout) {
        if (workout == null) {
            return null;
        }
        ExerciseMuscles exerciseMuscles = exerciseMuscleRepository.findByExerciseIdIn(workout.exerciseIds());
        List<MuscleCategory> muscles = muscleCategoryRepository.findAllByExerciseIdIn(workout.exerciseIds());

        return workout.title(exerciseMuscles, muscles);
    }
}
