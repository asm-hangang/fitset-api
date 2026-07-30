package com.fitset.exercise.domain;

import jakarta.persistence.AttributeConverter;
import jakarta.persistence.Converter;

/**
 * {@link Difficulty}를 DB에 소문자 key 문자열로 저장한다.
 */
@Converter(autoApply = true)
public class DifficultyConverter implements AttributeConverter<Difficulty, String> {

    @Override
    public String convertToDatabaseColumn(Difficulty difficulty) {
        return difficulty == null ? null : difficulty.getKey();
    }

    @Override
    public Difficulty convertToEntityAttribute(String key) {
        return key == null ? null : Difficulty.fromKey(key);
    }
}
