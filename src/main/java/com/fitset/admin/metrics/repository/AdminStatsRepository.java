package com.fitset.admin.metrics.repository;

import com.fitset.admin.metrics.domain.DailyCount;
import com.fitset.admin.metrics.domain.DailyWorkout;
import com.fitset.admin.metrics.domain.ExerciseStat;
import com.fitset.admin.metrics.domain.ProfileSegment;
import com.fitset.admin.metrics.domain.ProviderCount;
import com.fitset.admin.metrics.domain.UserWorkoutStat;
import com.fitset.admin.metrics.domain.VisibilityCount;
import com.fitset.admin.metrics.domain.WorkoutDurationCount;
import com.fitset.admin.metrics.domain.WorkoutTimeSlot;
import com.fitset.admin.metrics.domain.WorkoutTotal;
import com.fitset.core.social.domain.FeedCount;
import com.fitset.core.training.domain.Workout;
import java.time.Instant;
import java.util.List;
import java.util.UUID;
import org.springframework.data.domain.Limit;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.Repository;
import org.springframework.data.repository.query.Param;

public interface AdminStatsRepository extends Repository<Workout, UUID> {

    @Query(
            """
            select new com.fitset.admin.metrics.domain.DailyCount(cast(u.createdAt + 9 hour as LocalDate), count(u))
            from SocialUser u
            where u.createdAt >= :since
            group by cast(u.createdAt + 9 hour as LocalDate)""")
    List<DailyCount> findDailySignupsSince(@Param("since") Instant since);

    @Query(
            """
            select new com.fitset.admin.metrics.domain.DailyWorkout(
                cast(w.startedAt + 9 hour as LocalDate), count(w), count(distinct w.userId),
                sum(w.activeDuration), sum(w.totalVolume))
            from Workout w
            where w.startedAt >= :since and w.deletedAt is null
            group by cast(w.startedAt + 9 hour as LocalDate)""")
    List<DailyWorkout> findDailyWorkoutsSince(@Param("since") Instant since);

    @Query(
            """
            select new com.fitset.admin.metrics.domain.WorkoutTotal(
                count(w), count(distinct w.userId), coalesce(sum(w.activeDuration), 0L), coalesce(sum(w.totalVolume), 0bd))
            from Workout w
            where w.startedAt >= :since and w.startedAt < :until and w.deletedAt is null""")
    WorkoutTotal findWorkoutTotalBetween(@Param("since") Instant since, @Param("until") Instant until);

    @Query(
            """
            select new com.fitset.admin.metrics.domain.DailyCount(cast(w.startedAt + 9 hour as LocalDate), count(s))
            from WorkoutExerciseSet s join s.workoutExercise e join e.workout w
            where w.startedAt >= :since and w.startedAt < :until and w.deletedAt is null
            group by cast(w.startedAt + 9 hour as LocalDate)""")
    List<DailyCount> findDailySetsBetween(@Param("since") Instant since, @Param("until") Instant until);

    @Query(
            """
            select new com.fitset.admin.metrics.domain.ExerciseStat(e.exerciseId, count(distinct w.id), count(distinct w.userId), count(s))
            from WorkoutExercise e join e.workout w left join e.sets s
            where w.startedAt >= :since and w.startedAt < :until and w.deletedAt is null
            group by e.exerciseId""")
    List<ExerciseStat> findExerciseStatsBetween(@Param("since") Instant since, @Param("until") Instant until);

    @Query(
            """
            select new com.fitset.admin.metrics.domain.WorkoutTimeSlot(
                extract(day of week from w.startedAt + 9 hour), extract(hour from w.startedAt + 9 hour), count(w))
            from Workout w
            where w.startedAt >= :since and w.startedAt < :until and w.deletedAt is null
            group by extract(day of week from w.startedAt + 9 hour), extract(hour from w.startedAt + 9 hour)""")
    List<WorkoutTimeSlot> findWorkoutTimeSlotsBetween(@Param("since") Instant since, @Param("until") Instant until);

    @Query(
            """
            select new com.fitset.admin.metrics.domain.WorkoutDurationCount(cast(floor(w.activeDuration / 600.0) as Integer), count(w))
            from Workout w
            where w.startedAt >= :since and w.startedAt < :until and w.deletedAt is null
            group by cast(floor(w.activeDuration / 600.0) as Integer)""")
    List<WorkoutDurationCount> findWorkoutDurationsBetween(
            @Param("since") Instant since, @Param("until") Instant until);

    @Query(
            """
            select count(distinct w.userId)
            from Workout w
            where w.startedAt >= :since and w.startedAt < :until and w.deletedAt is null""")
    long countActiveUsersBetween(@Param("since") Instant since, @Param("until") Instant until);

    @Query("select count(u) from SocialUser u where u.createdAt >= :since and u.createdAt < :until")
    long countSignupsBetween(@Param("since") Instant since, @Param("until") Instant until);

    @Query(
            """
            select count(p)
            from UserProfile p join SocialUser u on u.id = p.userId
            where u.createdAt >= :since and u.createdAt < :until""")
    long countProfilesSignedUpBetween(@Param("since") Instant since, @Param("until") Instant until);

    @Query(
            """
            select count(distinct w.userId)
            from Workout w join SocialUser u on u.id = w.userId
            where u.createdAt >= :since and u.createdAt < :until and w.deletedAt is null""")
    long countWorkoutUsersSignedUpBetween(@Param("since") Instant since, @Param("until") Instant until);

    @Query(
            """
            select new com.fitset.admin.metrics.domain.ProviderCount(u.provider, count(u))
            from SocialUser u
            group by u.provider""")
    List<ProviderCount> findProviderCounts();

    @Query(
            """
            select new com.fitset.admin.metrics.domain.ProfileSegment(p.gender, p.level, p.workoutGoal, year(p.birthDate), count(p))
            from UserProfile p
            group by p.gender, p.level, p.workoutGoal, year(p.birthDate)""")
    List<ProfileSegment> findProfileSegments();

    @Query(
            """
            select new com.fitset.admin.metrics.domain.UserWorkoutStat(w.userId, count(w), sum(w.activeDuration), sum(w.totalVolume))
            from Workout w
            where w.startedAt >= :since and w.startedAt < :until and w.deletedAt is null
            group by w.userId
            order by count(w) desc, sum(w.activeDuration) desc, w.userId""")
    List<UserWorkoutStat> findTopWorkoutUsersBetween(
            @Param("since") Instant since, @Param("until") Instant until, Limit limit);

    @Query(
            """
            select new com.fitset.admin.metrics.domain.DailyCount(cast(f.createdAt + 9 hour as LocalDate), count(f))
            from Feed f
            where f.createdAt >= :since and f.createdAt < :until
            group by cast(f.createdAt + 9 hour as LocalDate)""")
    List<DailyCount> findDailyFeedsBetween(@Param("since") Instant since, @Param("until") Instant until);

    @Query(
            """
            select new com.fitset.admin.metrics.domain.DailyCount(cast(c.createdAt + 9 hour as LocalDate), count(c))
            from FeedComment c
            where c.createdAt >= :since and c.createdAt < :until
            group by cast(c.createdAt + 9 hour as LocalDate)""")
    List<DailyCount> findDailyCommentsBetween(@Param("since") Instant since, @Param("until") Instant until);

    @Query(
            """
            select new com.fitset.admin.metrics.domain.DailyCount(cast(l.createdAt + 9 hour as LocalDate), count(l))
            from FeedLike l
            where l.createdAt >= :since and l.createdAt < :until
            group by cast(l.createdAt + 9 hour as LocalDate)""")
    List<DailyCount> findDailyLikesBetween(@Param("since") Instant since, @Param("until") Instant until);

    @Query(
            """
            select new com.fitset.admin.metrics.domain.DailyCount(cast(f.createdAt + 9 hour as LocalDate), count(f))
            from Follow f
            where f.createdAt >= :since and f.createdAt < :until
            group by cast(f.createdAt + 9 hour as LocalDate)""")
    List<DailyCount> findDailyFollowsBetween(@Param("since") Instant since, @Param("until") Instant until);

    @Query(
            """
            select new com.fitset.admin.metrics.domain.VisibilityCount(f.sharing.visibility, count(f))
            from Feed f
            where f.createdAt >= :since and f.createdAt < :until
            group by f.sharing.visibility""")
    List<VisibilityCount> findFeedVisibilitiesBetween(@Param("since") Instant since, @Param("until") Instant until);

    @Query(
            """
            select new com.fitset.core.social.domain.FeedCount(l.feedId, count(l))
            from FeedLike l join Feed f on f.id = l.feedId
            where f.createdAt >= :since and f.createdAt < :until
            group by l.feedId
            order by count(l) desc, l.feedId desc""")
    List<FeedCount> findMostLikedFeedsBetween(
            @Param("since") Instant since, @Param("until") Instant until, Limit limit);
}
