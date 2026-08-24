package com.fitset.exercise.domain;

import java.util.List;

public enum MovementFamily {
    HORIZONTAL_PRESS(Grip.PRONATED, "bench-press", "chest-press"),
    VERTICAL_PRESS(Grip.PRONATED, "overhead-press", "shoulder-press", "military-press", "push-press"),
    LEG_PRESS(Grip.NEUTRAL, "leg-press"),
    PUSH_UP(Grip.PRONATED, "push-up", "pushup"),
    PUSHDOWN(Grip.PRONATED, "pushdown", "push-down"),
    FACE_PULL(Grip.PRONATED, "face-pull"),
    PULLDOWN(Grip.PRONATED, "pulldown"),
    PULL_UP(Grip.PRONATED, "pull-up", "chin-up"),
    PULLOVER(Grip.NEUTRAL, "pullover"),
    UPRIGHT_ROW(Grip.PRONATED, "upright-row"),
    INVERTED_ROW(Grip.PRONATED, "inverted-row"),
    ROW(Grip.PRONATED, "row"),
    LEG_CURL(Grip.NEUTRAL, "leg-curl"),
    WRIST_CURL(Grip.SUPINATED, "wrist-curl"),
    JEFFERSON_CURL(Grip.PRONATED, "jefferson-curl"),
    CURL(Grip.SUPINATED, "curl"),
    LEG_EXTENSION(Grip.NEUTRAL, "leg-extension"),
    BACK_EXTENSION(Grip.NEUTRAL, "back-extension", "hyperextension"),
    TRICEPS_EXTENSION(Grip.NEUTRAL, "extension", "skullcrusher"),
    KICKBACK(Grip.NEUTRAL, "kickback"),
    CALF_RAISE(Grip.NEUTRAL, "calf-raise"),
    LEG_RAISE(Grip.NEUTRAL, "leg-raise", "knee-raise"),
    LATERAL_RAISE(Grip.NEUTRAL, "lateral-raise", "side-raise"),
    FRONT_RAISE(Grip.PRONATED, "front-raise"),
    RAISE(Grip.NEUTRAL, "raise"),
    REVERSE_FLY(Grip.NEUTRAL, "reverse-fly", "rear-delt-fly", "rear-delt"),
    FLY(Grip.NEUTRAL, "fly", "flye"),
    SQUAT(Grip.PRONATED, "squat", "good-morning"),
    WALL_SIT(Grip.NEUTRAL, "wall-sit"),
    DEADLIFT(Grip.PRONATED, "deadlift", "rack-pull"),
    LUNGE(Grip.NEUTRAL, "lunge", "step-up"),
    SHRUG(Grip.PRONATED, "shrug"),
    THRUSTER(Grip.NEUTRAL, "thruster"),
    HIP_THRUST(Grip.PRONATED, "thrust", "bridge"),
    DIP(Grip.NEUTRAL, "dip"),
    CRUNCH(Grip.NEUTRAL, "crunch", "situp", "sit-up"),
    PLANK(Grip.PRONATED, "plank", "mountain-climber"),
    SUPERMAN(Grip.PRONATED, "superman"),
    ROTATION(Grip.NEUTRAL, "twist", "wood-chopper"),
    SIDE_BEND(Grip.NEUTRAL, "side-bend"),
    SNATCH(Grip.ROTATING, "snatch"),
    CLEAN_AND_PRESS(Grip.ROTATING, "clean-and-press"),
    SWING(Grip.PRONATED, "swing"),
    CARRY(Grip.NEUTRAL, "carry"),
    WINDMILL(Grip.NEUTRAL, "windmill"),
    HIP_ABDUCTION(Grip.NEUTRAL, "hip-abduction", "abduction"),
    JUMP(Grip.NEUTRAL, "jump"),
    BURPEE(Grip.PRONATED, "burpee"),
    STRETCH(Grip.NEUTRAL, "stretch"),
    UNKNOWN(Grip.NEUTRAL);

    private final Grip defaultGrip;
    private final List<String> keywords;

    MovementFamily(Grip defaultGrip, String... keywords) {
        this.defaultGrip = defaultGrip;
        this.keywords = List.of(keywords);
    }

    public static MovementFamily resolve(String token) {
        for (MovementFamily family : values()) {
            if (family.keywords.stream().anyMatch(token::contains)) {
                return family;
            }
        }
        return UNKNOWN;
    }

    public Grip defaultGrip() {
        return defaultGrip;
    }
}
