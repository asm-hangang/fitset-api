package com.fitset.exercise.domain;

import java.util.List;
import java.util.Set;
import java.util.stream.Collectors;

public record WristProfile(
        MovementFamily family,
        Grip grip,
        Set<String> postures,
        boolean unilateral
) {

    private static final List<String> POSTURE_TOKENS =
            List.of("incline", "decline", "seated", "standing", "lying", "kneeling", "bent-over", "elevated");
    private static final List<String> UNILATERAL_TOKENS = List.of("single-arm", "one-arm", "alternating");

    public static WristProfile from(String slug) {
        MovementFamily family = MovementFamily.resolve(slug);
        return new WristProfile(family, gripOf(slug, family), posturesOf(slug), isUnilateral(slug));
    }

    public boolean matches(WristProfile other) {
        return family != MovementFamily.UNKNOWN && family == other.family && grip == other.grip;
    }

    private static Grip gripOf(String slug, MovementFamily family) {
        if (slug.contains("arnold")) {
            return Grip.ROTATING;
        }
        if (slug.contains("hammer") || slug.contains("rope") || slug.contains("neutral")) {
            return Grip.NEUTRAL;
        }
        if (slug.contains("underhand") || slug.contains("chin-up")) {
            return Grip.SUPINATED;
        }
        if (slug.contains("overhand")) {
            return Grip.PRONATED;
        }
        if (slug.contains("reverse")) {
            return family.defaultGrip().flipped();
        }
        return family.defaultGrip();
    }

    private static Set<String> posturesOf(String slug) {
        return POSTURE_TOKENS.stream().filter(slug::contains).collect(Collectors.toUnmodifiableSet());
    }

    private static boolean isUnilateral(String slug) {
        return UNILATERAL_TOKENS.stream().anyMatch(slug::contains);
    }
}
