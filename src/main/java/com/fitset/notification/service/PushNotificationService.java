package com.fitset.notification.service;

import com.fitset.exercise.repository.ExerciseMuscleRepository;
import com.fitset.exercise.repository.MuscleRepository;
import com.fitset.notification.client.FcmClient;
import com.fitset.notification.domain.Notification;
import com.fitset.notification.domain.PushToken;
import com.fitset.notification.dto.PushMessage;
import com.fitset.notification.repository.PushTokenRepository;
import com.fitset.social.repository.FeedCommentRepository;
import com.fitset.social.repository.FeedRepository;
import com.fitset.user.domain.UserSetting;
import com.fitset.user.repository.UserProfileRepository;
import com.fitset.user.repository.UserSettingRepository;
import com.fitset.workout.domain.Workout;
import com.fitset.workout.repository.WorkoutRepository;
import java.util.List;
import java.util.Optional;
import lombok.RequiredArgsConstructor;
import org.springframework.scheduling.annotation.Async;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Propagation;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.transaction.event.TransactionalEventListener;

@Service
@RequiredArgsConstructor
public class PushNotificationService {

    private final UserSettingRepository userSettingRepository;
    private final PushTokenRepository pushTokenRepository;
    private final UserProfileRepository userProfileRepository;
    private final FeedRepository feedRepository;
    private final FeedCommentRepository feedCommentRepository;
    private final WorkoutRepository workoutRepository;
    private final ExerciseMuscleRepository exerciseMuscleRepository;
    private final MuscleRepository muscleRepository;
    private final FcmClient fcmClient;

    @Async
    @TransactionalEventListener
    @Transactional(propagation = Propagation.REQUIRES_NEW)
    public void sendPushNotification(Notification notification) {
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

        Optional<Workout> workout = Optional.ofNullable(notification.getFeedId())
                .flatMap(feedRepository::findById)
                .flatMap(feed -> workoutRepository.findById(feed.getWorkoutId()));
        PushMessage message = PushMessage.of(
                notification,
                userProfileRepository.findByUserId(notification.getActorId()).orElseThrow(),
                workout.map(Workout::getId).orElse(null),
                workout.map(found -> found.title(
                                exerciseMuscleRepository.findByExerciseIdIn(found.exerciseIds()),
                                muscleRepository.findAllByExerciseIdIn(found.exerciseIds())))
                        .orElse(null),
                Optional.ofNullable(notification.getCommentId()).flatMap(feedCommentRepository::findById).orElse(null));
        List<String> invalidTokens = fcmClient.send(tokens, message);

        pushTokenRepository.deleteAllByTokenIn(invalidTokens);
    }
}
