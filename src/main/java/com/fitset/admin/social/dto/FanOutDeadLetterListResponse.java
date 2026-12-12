package com.fitset.admin.social.dto;

import com.fitset.core.social.infra.FeedFanOutDeadLetter;
import java.time.Instant;
import java.util.List;

public record FanOutDeadLetterListResponse(long count, List<DeadLetterResponse> items) {

    public record DeadLetterResponse(String messageId, String feedId, Instant sentAt) {}

    public static FanOutDeadLetterListResponse of(long count, List<FeedFanOutDeadLetter> deadLetters) {
        return new FanOutDeadLetterListResponse(
                count,
                deadLetters.stream()
                        .map(deadLetter -> new DeadLetterResponse(
                                deadLetter.messageId(), deadLetter.feedId(), deadLetter.sentAt()))
                        .toList());
    }
}
