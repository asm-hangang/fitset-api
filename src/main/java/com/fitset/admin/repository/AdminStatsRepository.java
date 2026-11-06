package com.fitset.admin.repository;

import com.fitset.admin.domain.DailySignup;
import com.fitset.admin.domain.DailyWorkout;
import com.fitset.domain.training.workout.domain.Workout;
import java.time.Instant;
import java.util.List;
import java.util.UUID;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.Repository;
import org.springframework.data.repository.query.Param;

public interface AdminStatsRepository extends Repository<Workout, UUID> {

    @Query("""
            select new com.fitset.admin.domain.DailySignup(cast(u.createdAt + 9 hour as LocalDate), count(u))
            from SocialUser u
            where u.createdAt >= :since
            group by cast(u.createdAt + 9 hour as LocalDate)""")
    List<DailySignup> findDailySignupsSince(@Param("since") Instant since);

    @Query("""
            select new com.fitset.admin.domain.DailyWorkout(
                cast(w.startedAt + 9 hour as LocalDate), count(w), count(distinct w.userId))
            from Workout w
            where w.startedAt >= :since and w.deletedAt is null
            group by cast(w.startedAt + 9 hour as LocalDate)""")
    List<DailyWorkout> findDailyWorkoutsSince(@Param("since") Instant since);
}
