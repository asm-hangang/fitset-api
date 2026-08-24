package com.fitset.exercise.implement;

import com.fitset.exercise.domain.Exercise;
import com.fitset.exercise.domain.MuscleRole;
import com.fitset.exercise.domain.SimilarExercise;
import com.fitset.exercise.domain.WristProfile;
import java.util.Comparator;
import java.util.List;
import java.util.Set;
import java.util.UUID;
import org.springframework.stereotype.Component;

@Component
public class SimilarExerciseFinder {

    private static final int POSTURE_WEIGHT = 3;
    private static final int EQUIPMENT_WEIGHT = 2;
    private static final int PRIMARY_MUSCLE_WEIGHT = 2;
    private static final int SECONDARY_MUSCLE_WEIGHT = 1;
    private static final int UNILATERAL_MISMATCH_PENALTY = 2;

    public List<SimilarExercise> find(Exercise target, List<Exercise> candidates, int limit) {
        WristProfile targetProfile = WristProfile.from(target.movementToken());
        Comparator<SimilarExercise> byScoreDesc = Comparator.comparingInt(SimilarExercise::score).reversed();

        return candidates.stream()
                .filter(candidate -> !candidate.getId().equals(target.getId()))
                .filter(candidate -> targetProfile.matches(WristProfile.from(candidate.movementToken())))
                .map(candidate -> calculator(target, targetProfile, candidate))
                .sorted(byScoreDesc.thenComparing(similar -> similar.exercise().movementToken(), Comparator.naturalOrder()))
                .limit(limit)
                .toList();
    }

    private SimilarExercise calculator(Exercise target, WristProfile targetProfile, Exercise candidate) {
        WristProfile candidateProfile = WristProfile.from(candidate.movementToken());
        List<UUID> sharedPrimary =
                intersect(target.muscleIdsOf(MuscleRole.PRIMARY), candidate.muscleIdsOf(MuscleRole.PRIMARY));
        List<UUID> sharedSecondary =
                intersect(target.muscleIdsOf(MuscleRole.SECONDARY), candidate.muscleIdsOf(MuscleRole.SECONDARY));

        int score = PRIMARY_MUSCLE_WEIGHT * sharedPrimary.size() + SECONDARY_MUSCLE_WEIGHT * sharedSecondary.size();
        if (targetProfile.postures().equals(candidateProfile.postures())) {
            score += POSTURE_WEIGHT;
        }
        if (target.getEquipmentId().equals(candidate.getEquipmentId())) {
            score += EQUIPMENT_WEIGHT;
        }
        if (targetProfile.unilateral() != candidateProfile.unilateral()) {
            score -= UNILATERAL_MISMATCH_PENALTY;
        }
        return new SimilarExercise(candidate, score, sharedPrimary);
    }

    private List<UUID> intersect(List<UUID> base, List<UUID> other) {
        Set<UUID> baseSet = Set.copyOf(base);
        return other.stream().filter(baseSet::contains).toList();
    }
}
