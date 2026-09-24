package com.fitset.workouttemplate.service;

import static com.fitset.workout.domain.QWorkout.workout;
import static com.fitset.workouttemplate.domain.QWorkoutExerciseSetTemplate.workoutExerciseSetTemplate;
import static com.fitset.workouttemplate.domain.QWorkoutExerciseTemplate.workoutExerciseTemplate;
import static com.fitset.workouttemplate.domain.QWorkoutTemplate.workoutTemplate;
import static java.util.stream.Collectors.toSet;

import com.fitset._common.exception.custom.FitsetClientErrorException;
import com.fitset._common.exception.errorcode.ClientErrorCode;
import com.fitset._common.dto.PaginationResponse;
import com.fitset._common.dto.PageQuery;
import com.fitset.exercise.domain.Exercise;
import com.fitset.exercise.repository.ExerciseRepository;
import com.fitset.workouttemplate.domain.WorkoutExerciseTemplate;
import com.fitset.workouttemplate.domain.WorkoutTemplate;
import com.fitset.workouttemplate.domain.WorkoutTemplateSummary;
import com.fitset.workouttemplate.dto.CreateWorkoutTemplateRequest;
import com.fitset.workouttemplate.dto.WorkoutTemplateDetailResponse;
import com.fitset.workouttemplate.dto.WorkoutTemplateSummaryResponse;
import com.fitset.workouttemplate.repository.WorkoutTemplateRepository;
import com.querydsl.core.types.Projections;
import com.querydsl.jpa.JPAExpressions;
import com.querydsl.jpa.impl.JPAQueryFactory;
import java.util.List;
import java.util.Set;
import java.util.UUID;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
@RequiredArgsConstructor
@Transactional(readOnly = true)
public class WorkoutTemplateService {

    private final WorkoutTemplateRepository workoutTemplateRepository;
    private final ExerciseRepository exerciseRepository;
    private final JPAQueryFactory queryFactory;

    public PaginationResponse<WorkoutTemplateSummaryResponse> getWorkoutTemplates(
            UUID loginUserId,
            int page,
            int limit
    ) {
        PageQuery query = PageQuery.of(page, limit);
        List<WorkoutTemplateSummary> rows = queryFactory
                .select(Projections.constructor(WorkoutTemplateSummary.class,
                        workoutTemplate.id,
                        workoutTemplate.name,
                        workoutTemplate.aiGenerated,
                        workoutExerciseTemplate.countDistinct().intValue(),
                        workoutExerciseSetTemplate.count().intValue(),
                        JPAExpressions.select(workout.startedAt.max())
                                .from(workout)
                                .where(workout.workoutTemplateId.eq(workoutTemplate.id)),
                        workoutTemplate.updatedAt))
                .from(workoutTemplate)
                .leftJoin(workoutTemplate.exercises, workoutExerciseTemplate)
                .leftJoin(workoutExerciseTemplate.sets, workoutExerciseSetTemplate)
                .where(workoutTemplate.userId.eq(loginUserId))
                .groupBy(workoutTemplate.id, workoutTemplate.name, workoutTemplate.aiGenerated,
                        workoutTemplate.updatedAt)
                .orderBy(workoutTemplate.updatedAt.desc(), workoutTemplate.id.desc())
                .offset(query.offset())
                .limit(query.limit() + 1L)
                .fetch();
        List<WorkoutTemplateSummary> summaries = rows.stream().limit(query.limit()).toList();
        List<WorkoutExerciseTemplate> workoutExercises = queryFactory
                .selectFrom(workoutExerciseTemplate)
                .where(workoutExerciseTemplate.workoutTemplate.id.in(
                        summaries.stream().map(WorkoutTemplateSummary::id).toList()))
                .orderBy(workoutExerciseTemplate.sortOrder.asc())
                .fetch();
        List<Exercise> exercises = exerciseRepository.findAllByIdIn(
                workoutExercises.stream().map(WorkoutExerciseTemplate::getExerciseId).collect(toSet()));

        return new PaginationResponse<>(
                WorkoutTemplateSummaryResponse.ofAll(summaries, workoutExercises, exercises),
                rows.size() > query.limit());
    }

    public WorkoutTemplateDetailResponse getWorkoutTemplate(UUID loginUserId, UUID workoutTemplateId) {
        WorkoutTemplate found = workoutTemplateRepository.findById(workoutTemplateId)
                .orElseThrow(() -> new FitsetClientErrorException(ClientErrorCode.ROUTINE_NOT_FOUND));
        found.verifyOwner(loginUserId);
        List<Exercise> exercises = exerciseRepository.findAllByIdIn(found.exerciseIds());

        return WorkoutTemplateDetailResponse.of(found, exercises);
    }

    @Transactional
    public UUID createWorkoutTemplate(UUID loginUserId, CreateWorkoutTemplateRequest request) {
        verifyExercisesExist(request.exerciseIds());

        return workoutTemplateRepository.save(request.toWorkoutTemplate(loginUserId)).getId();
    }

    @Transactional
    public void updateWorkoutTemplate(
            UUID loginUserId,
            UUID workoutTemplateId,
            CreateWorkoutTemplateRequest request
    ) {
        WorkoutTemplate workoutTemplate = workoutTemplateRepository.findById(workoutTemplateId)
                .orElseThrow(() -> new FitsetClientErrorException(ClientErrorCode.ROUTINE_NOT_FOUND));
        workoutTemplate.verifyOwner(loginUserId);
        verifyExercisesExist(request.exerciseIds());

        workoutTemplate.replaceWith(request.toWorkoutTemplate(loginUserId));
    }

    @Transactional
    public void deleteWorkoutTemplate(UUID loginUserId, UUID workoutTemplateId) {
        WorkoutTemplate workoutTemplate = workoutTemplateRepository.findById(workoutTemplateId)
                .orElseThrow(() -> new FitsetClientErrorException(ClientErrorCode.ROUTINE_NOT_FOUND));
        workoutTemplate.verifyOwner(loginUserId);

        workoutTemplateRepository.delete(workoutTemplate);
    }

    private void verifyExercisesExist(Set<UUID> exerciseIds) {
        if (exerciseRepository.countByIdIn(exerciseIds) != exerciseIds.size()) {
            throw new FitsetClientErrorException(ClientErrorCode.EXERCISE_NOT_FOUND);
        }
    }
}
