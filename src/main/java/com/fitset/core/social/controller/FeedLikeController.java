package com.fitset.core.social.controller;

import com.fitset.core.social.service.FeedLikeService;
import com.fitset.global.security.web.LoginUser;
import java.util.UUID;
import lombok.RequiredArgsConstructor;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.http.HttpStatus;
import org.springframework.resilience.annotation.Retryable;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequiredArgsConstructor
public class FeedLikeController {

    private final FeedLikeService feedLikeService;

    @ResponseStatus(HttpStatus.NO_CONTENT)
    @Retryable(includes = DataIntegrityViolationException.class, maxRetries = 1, delay = 0)
    @PostMapping("/api/v1/feeds/{feedId}/likes")
    public void likeFeed(@LoginUser UUID loginUserId, @PathVariable UUID feedId) {
        feedLikeService.likeFeed(loginUserId, feedId);
    }

    @ResponseStatus(HttpStatus.NO_CONTENT)
    @DeleteMapping("/api/v1/feeds/{feedId}/likes")
    public void unlikeFeed(@LoginUser UUID loginUserId, @PathVariable UUID feedId) {
        feedLikeService.unlikeFeed(loginUserId, feedId);
    }
}
