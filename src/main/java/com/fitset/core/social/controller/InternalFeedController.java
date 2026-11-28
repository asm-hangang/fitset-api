package com.fitset.core.social.controller;

import com.fitset.core.social.service.FeedReactionCountService;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequiredArgsConstructor
public class InternalFeedController {

    private final FeedReactionCountService feedReactionCountService;

    @ResponseStatus(HttpStatus.NO_CONTENT)
    @PostMapping("/internal/v1/feed-reaction-count-flushes")
    public void flushReactionCounts() {
        feedReactionCountService.flushReactionCounts();
    }

    @ResponseStatus(HttpStatus.NO_CONTENT)
    @PutMapping("/internal/v1/feed-reaction-counts")
    public void reconcileReactionCounts(@RequestParam(defaultValue = "false") boolean all) {
        feedReactionCountService.reconcileReactionCounts(all);
    }
}
