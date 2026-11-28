package com.fitset.core.social.controller;

import com.fitset.core.social.dto.FeedDetailResponse;
import com.fitset.core.social.dto.FeedListResponse;
import com.fitset.core.social.service.FeedService;
import com.fitset.global.common.PageQuery;
import com.fitset.global.security.LoginUser;
import java.util.UUID;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequiredArgsConstructor
public class FeedController {

    private final FeedService feedService;

    @ResponseStatus(HttpStatus.OK)
    @GetMapping("/api/v1/feeds")
    public FeedListResponse getFeeds(
            @LoginUser UUID loginUserId,
            @RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "20") int limit
    ) {
        return feedService.getFeeds(loginUserId, PageQuery.of(page, limit));
    }

    @ResponseStatus(HttpStatus.OK)
    @GetMapping("/api/v1/feeds/{feedId}")
    public FeedDetailResponse getFeed(
            @LoginUser UUID loginUserId,
            @PathVariable UUID feedId
    ) {
        return feedService.getFeed(loginUserId, feedId);
    }

    @ResponseStatus(HttpStatus.OK)
    @GetMapping("/api/v1/users/{userId}/feeds")
    public FeedListResponse getUserFeeds(
            @LoginUser UUID loginUserId,
            @PathVariable UUID userId,
            @RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "20") int limit
    ) {
        return feedService.getUserFeeds(loginUserId, userId, PageQuery.of(page, limit));
    }
}
