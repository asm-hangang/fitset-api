package com.fitset.admin.social.service;

import com.fitset.admin.social.dto.FanOutDeadLetterListResponse;
import com.fitset.core.social.infra.FeedFanOutDeadLetter;
import com.fitset.core.social.infra.FeedFanOutDeadLetterQueue;
import java.util.List;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;

@Service
@RequiredArgsConstructor
public class AdminFanOutDeadLetterService {

    private final FeedFanOutDeadLetterQueue feedFanOutDeadLetterQueue;

    public FanOutDeadLetterListResponse getFanOutDeadLetters() {
        List<FeedFanOutDeadLetter> deadLetters = feedFanOutDeadLetterQueue.peek();
        long count = feedFanOutDeadLetterQueue.count();

        return FanOutDeadLetterListResponse.of(count, deadLetters);
    }

    public void redriveFanOutDeadLetters() {
        feedFanOutDeadLetterQueue.redrive();
    }
}
