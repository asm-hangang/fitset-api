package com.fitset.feed.controller;

import com.fitset._common.dto.PaginationResponse;
import com.fitset._config.LoginUser;
import com.fitset.feed.dto.CreateCommentRequest;
import com.fitset.feed.dto.CreateCommentResponse;
import com.fitset.feed.dto.CreateFeedRequest;
import com.fitset.feed.dto.CreateFeedResponse;
import com.fitset.feed.dto.FeedDetailResponse;
import com.fitset.feed.dto.FeedSummaryResponse;
import com.fitset.feed.service.FeedService;
import jakarta.validation.Valid;
import java.util.UUID;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequiredArgsConstructor
public class FeedController implements FeedApi {

    private final FeedService feedService;

    @Override
    @ResponseStatus(HttpStatus.OK)
    @GetMapping("/api/v1/feeds")
    public PaginationResponse<FeedSummaryResponse> getFeeds(
            @LoginUser UUID loginUserId,
            @RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "20") int limit
    ) {
        return feedService.getFeeds(loginUserId, page, limit);
    }

    @Override
    @ResponseStatus(HttpStatus.OK)
    @GetMapping("/api/v1/feeds/{feedId}")
    public FeedDetailResponse getFeed(
            @LoginUser UUID loginUserId,
            @PathVariable UUID feedId
    ) {
        return feedService.getFeed(loginUserId, feedId);
    }

    @Override
    @ResponseStatus(HttpStatus.CREATED)
    @PostMapping("/api/v1/feeds")
    public CreateFeedResponse createFeed(
            @LoginUser UUID loginUserId,
            @Valid @RequestBody CreateFeedRequest request
    ) {
        return new CreateFeedResponse(feedService.createFeed(loginUserId, request));
    }

    @Override
    @ResponseStatus(HttpStatus.NO_CONTENT)
    @DeleteMapping("/api/v1/feeds/{feedId}")
    public void deleteFeed(
            @LoginUser UUID loginUserId,
            @PathVariable UUID feedId
    ) {
        feedService.deleteFeed(loginUserId, feedId);
    }

    @Override
    @ResponseStatus(HttpStatus.CREATED)
    @PostMapping("/api/v1/feeds/{feedId}/comments")
    public CreateCommentResponse createComment(
            @LoginUser UUID loginUserId,
            @PathVariable UUID feedId,
            @Valid @RequestBody CreateCommentRequest request
    ) {
        return new CreateCommentResponse(feedService.createComment(loginUserId, feedId, request));
    }

    @Override
    @ResponseStatus(HttpStatus.NO_CONTENT)
    @DeleteMapping("/api/v1/feeds/{feedId}/comments/{commentId}")
    public void deleteComment(
            @LoginUser UUID loginUserId,
            @PathVariable UUID feedId,
            @PathVariable UUID commentId
    ) {
        feedService.deleteComment(loginUserId, feedId, commentId);
    }

    @Override
    @ResponseStatus(HttpStatus.NO_CONTENT)
    @PostMapping("/api/v1/feeds/{feedId}/likes")
    public void likeFeed(
            @LoginUser UUID loginUserId,
            @PathVariable UUID feedId
    ) {
        feedService.likeFeed(loginUserId, feedId);
    }

    @Override
    @ResponseStatus(HttpStatus.NO_CONTENT)
    @DeleteMapping("/api/v1/feeds/{feedId}/likes")
    public void unlikeFeed(
            @LoginUser UUID loginUserId,
            @PathVariable UUID feedId
    ) {
        feedService.unlikeFeed(loginUserId, feedId);
    }
}
