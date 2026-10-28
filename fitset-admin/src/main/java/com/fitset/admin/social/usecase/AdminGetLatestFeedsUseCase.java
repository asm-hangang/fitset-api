package com.fitset.admin.social.usecase;

import static java.util.stream.Collectors.toUnmodifiableSet;

import com.fitset.admin.social.usecase.mapper.AdminGetLatestFeedsMapper;
import com.fitset.core.domain.common.dto.PageQuery;
import com.fitset.core.domain.exercise.ExerciseMuscle;
import com.fitset.core.domain.exercise.ExerciseMuscleRepository;
import com.fitset.core.domain.exercise.muscle.MuscleCategory;
import com.fitset.core.domain.exercise.muscle.MuscleCategoryRepository;
import com.fitset.core.domain.social.comment.FeedCommentRepository;
import com.fitset.core.domain.social.feed.Feed;
import com.fitset.core.domain.social.feed.FeedCount;
import com.fitset.core.domain.social.feed.FeedLikeRepository;
import com.fitset.core.domain.social.feed.FeedRepository;
import com.fitset.core.domain.social.feed.FeedVisibility;
import com.fitset.core.domain.user.profile.UserProfile;
import com.fitset.core.domain.user.profile.UserProfileRepository;
import com.fitset.core.domain.workout.Workout;
import com.fitset.core.domain.workout.WorkoutRepository;
import java.time.Instant;
import java.util.List;
import java.util.Set;
import java.util.UUID;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Slice;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

@Component
@RequiredArgsConstructor
@Transactional(readOnly = true)
public class AdminGetLatestFeedsUseCase {

    private final FeedRepository feedRepository;
    private final FeedCommentRepository feedCommentRepository;
    private final FeedLikeRepository feedLikeRepository;
    private final UserProfileRepository userProfileRepository;
    private final WorkoutRepository workoutRepository;
    private final ExerciseMuscleRepository exerciseMuscleRepository;
    private final MuscleCategoryRepository muscleCategoryRepository;

    public record Input(
            int page,
            int limit
    ) {
    }

    public record Output(
            List<Feed> items,
            boolean hasNext
    ) {

        public record Feed(
                UUID id,
                UUID userId,
                String nickname,
                String title,
                String content,
                FeedVisibility visibility,
                long likeCount,
                long commentCount,
                Instant createdAt
        ) {
        }
    }

    public Output execute(Input input) {
        PageRequest pageRequest = PageQuery.of(input.page(), input.limit()).toPageRequest();
        Slice<Feed> feeds = feedRepository.findLatestPage(pageRequest);
        List<UUID> feedIds = feeds.getContent().stream().map(Feed::getId).toList();
        List<UUID> workoutIds = feeds.getContent().stream().map(Feed::getWorkoutId).toList();
        List<Workout> workouts = workoutRepository.findAllByIdIn(workoutIds);
        Set<UUID> exerciseIds = workouts.stream()
                .flatMap(workout -> workout.exerciseIds().stream())
                .collect(toUnmodifiableSet());
        List<ExerciseMuscle> exerciseMuscles = exerciseMuscleRepository.findByExerciseIdIn(exerciseIds);
        List<MuscleCategory> muscles = muscleCategoryRepository.findAllByExerciseIdIn(exerciseIds);
        List<UUID> authorIds = feeds.getContent().stream().map(Feed::getUserId).toList();
        List<UserProfile> authors = userProfileRepository.findAllByUserIdIn(authorIds);
        List<FeedCount> likeCounts = feedLikeRepository.countAllByFeedIdIn(feedIds);
        List<FeedCount> commentCounts = feedCommentRepository.countAllByFeedIdIn(feedIds);

        return AdminGetLatestFeedsMapper.toOutput(
                feeds, workouts, exerciseMuscles, muscles, authors, likeCounts, commentCounts);
    }
}
