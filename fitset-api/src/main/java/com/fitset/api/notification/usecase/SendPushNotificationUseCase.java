package com.fitset.api.notification.usecase;

import com.fitset.core.domain.exercise.ExerciseMuscle;
import com.fitset.core.domain.exercise.MuscleCategory;
import com.fitset.core.domain.exercise.repository.ExerciseMuscleRepository;
import com.fitset.core.domain.exercise.repository.MuscleCategoryRepository;
import com.fitset.core.domain.notification.Notification;
import com.fitset.core.domain.notification.PushToken;
import com.fitset.core.domain.notification.repository.PushTokenRepository;
import com.fitset.core.domain.social.FeedComment;
import com.fitset.core.domain.social.repository.FeedCommentRepository;
import com.fitset.core.domain.social.repository.FeedRepository;
import com.fitset.core.domain.user.UserProfile;
import com.fitset.core.domain.user.UserSetting;
import com.fitset.core.domain.user.repository.UserProfileRepository;
import com.fitset.core.domain.user.repository.UserSettingRepository;
import com.fitset.core.domain.workout.Workout;
import com.fitset.core.domain.workout.repository.WorkoutRepository;
import com.fitset.core.infra.firebase.FcmClient;
import java.util.List;
import java.util.Optional;
import lombok.RequiredArgsConstructor;
import org.springframework.scheduling.annotation.Async;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Propagation;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.transaction.event.TransactionalEventListener;

@Component
@RequiredArgsConstructor
public class SendPushNotificationUseCase {

    private final UserSettingRepository userSettingRepository;
    private final PushTokenRepository pushTokenRepository;
    private final UserProfileRepository userProfileRepository;
    private final FeedRepository feedRepository;
    private final FeedCommentRepository feedCommentRepository;
    private final WorkoutRepository workoutRepository;
    private final ExerciseMuscleRepository exerciseMuscleRepository;
    private final MuscleCategoryRepository muscleCategoryRepository;
    private final FcmClient fcmClient;

    @Async
    @TransactionalEventListener
    @Transactional(propagation = Propagation.REQUIRES_NEW)
    public void execute(Notification notification) {
        UserSetting setting = userSettingRepository.findByUserId(notification.getRecipientId())
                .orElseGet(() -> UserSetting.defaultOf(notification.getRecipientId()));
        if (!setting.allowsPush(notification.getType())) {
            return;
        }
        List<String> tokens = pushTokenRepository.findAllByUserId(notification.getRecipientId()).stream()
                .map(PushToken::getToken)
                .toList();
        if (tokens.isEmpty()) {
            return;
        }

        UserProfile actor = userProfileRepository.findByUserId(notification.getActorId()).orElseThrow();
        FeedComment comment = Optional.ofNullable(notification.getCommentId())
                .flatMap(feedCommentRepository::findById)
                .orElse(null);
        Workout workout = Optional.ofNullable(notification.getFeedId())
                .flatMap(feedRepository::findById)
                .flatMap(feed -> workoutRepository.findById(feed.getWorkoutId()))
                .orElse(null);
        String workoutTitle = null;
        if (workout != null) {
            List<ExerciseMuscle> exerciseMuscles = exerciseMuscleRepository.findByExerciseIdIn(workout.exerciseIds());
            List<MuscleCategory> muscles = muscleCategoryRepository.findAllByExerciseIdIn(workout.exerciseIds());
            workoutTitle = workout.title(exerciseMuscles, muscles);
        }
        PushMessage message =
                PushMessage.of(notification, actor, workout == null ? null : workout.getId(), workoutTitle, comment);
        List<String> invalidTokens = fcmClient.send(tokens, message.title(), message.body(), message.data());

        pushTokenRepository.deleteAllByTokenIn(invalidTokens);
    }
}
