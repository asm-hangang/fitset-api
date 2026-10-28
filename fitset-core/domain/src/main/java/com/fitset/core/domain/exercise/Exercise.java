package com.fitset.core.domain.exercise;

import com.fitset.core.domain.common.BaseEntity;
import com.fitset.core.domain.common.exception.custom.FitsetClientErrorException;
import com.fitset.core.domain.common.exception.errorcode.ClientErrorCode;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.Table;
import java.util.List;
import java.util.UUID;
import lombok.AccessLevel;
import lombok.Getter;
import lombok.NoArgsConstructor;
import org.hibernate.annotations.JdbcTypeCode;
import org.hibernate.type.SqlTypes;

@Entity
@Table(name = "exercise")
@Getter
@NoArgsConstructor(access = AccessLevel.PROTECTED)
public class Exercise extends BaseEntity {

    private static final int MAX_NAME_LENGTH = 255;

    @Column(nullable = false)
    private String name;

    @Column(nullable = false, unique = true)
    private String thumbnailKey;

    @Column(nullable = false)
    private String videoKey;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false)
    private Difficulty difficulty;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false)
    private ExerciseType exerciseType;

    @Column(name = "equipment_id", nullable = false)
    private UUID equipmentId;

    @JdbcTypeCode(SqlTypes.JSON)
    @Column(nullable = false, columnDefinition = "json")
    private List<Instruction> instructions;

    public Exercise(
            String name,
            String thumbnailKey,
            String videoKey,
            Difficulty difficulty,
            ExerciseType exerciseType,
            UUID equipmentId,
            List<Instruction> instructions
    ) {
        this.name = name;
        this.thumbnailKey = thumbnailKey;
        this.videoKey = videoKey;
        this.difficulty = difficulty;
        this.exerciseType = exerciseType;
        this.equipmentId = equipmentId;
        this.instructions = instructions;
    }

    public void update(
            String name,
            Difficulty difficulty,
            ExerciseType exerciseType,
            UUID equipmentId,
            List<Instruction> instructions
    ) {
        verifyName(name);
        verifyInstructions(instructions);
        this.name = name;
        this.difficulty = difficulty;
        this.exerciseType = exerciseType;
        this.equipmentId = equipmentId;
        this.instructions = instructions;
        markUpdated();
    }

    private static void verifyName(String name) {
        if (name.isBlank() || name.length() > MAX_NAME_LENGTH) {
            throw new FitsetClientErrorException(ClientErrorCode.INVALID_REQUEST);
        }
    }

    private static void verifyInstructions(List<Instruction> instructions) {
        if (instructions.isEmpty() || instructions.stream().anyMatch(instruction -> instruction.content().isBlank())) {
            throw new FitsetClientErrorException(ClientErrorCode.INVALID_REQUEST);
        }
    }

    public void changeThumbnail(String thumbnailKey) {
        this.thumbnailKey = thumbnailKey;
        markUpdated();
    }
}
