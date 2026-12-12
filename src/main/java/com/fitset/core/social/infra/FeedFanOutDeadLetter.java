package com.fitset.core.social.infra;

import java.time.Instant;

public record FeedFanOutDeadLetter(String messageId, String feedId, Instant sentAt) {}
