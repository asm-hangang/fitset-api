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

    public static WristProfile from(String token) {
        MovementFamily family = MovementFamily.resolve(token);
        return new WristProfile(family, gripOf(token, family), posturesOf(token), isUnilateral(token));
    }

    public boolean matches(WristProfile other) {
        return family != MovementFamily.UNKNOWN && family == other.family && grip == other.grip;
    }

    private static Grip gripOf(String token, MovementFamily family) {
        if (token.contains("arnold")) {
            return Grip.ROTATING;
        }
        if (token.contains("hammer") || token.contains("rope") || token.contains("neutral")) {
            return Grip.NEUTRAL;
        }
        if (token.contains("underhand") || token.contains("chin-up")) {
            return Grip.SUPINATED;
        }
        if (token.contains("overhand")) {
            return Grip.PRONATED;
        }
        if (token.contains("reverse")) {
            return family.defaultGrip().flipped();
        }
        return family.defaultGrip();
    }

    private static Set<String> posturesOf(String token) {
        return POSTURE_TOKENS.stream().filter(token::contains).collect(Collectors.toUnmodifiableSet());
    }

    private static boolean isUnilateral(String token) {
        return UNILATERAL_TOKENS.stream().anyMatch(token::contains);
    }
}
