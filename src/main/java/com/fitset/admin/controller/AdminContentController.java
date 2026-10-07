package com.fitset.admin.controller;

import com.fitset._common.dto.PaginationResponse;
import com.fitset.admin.dto.AdminCommentResponse;
import com.fitset.admin.dto.AdminFeedResponse;
import com.fitset.social.service.FeedQueryService;
import com.fitset.social.service.FeedService;
import java.util.UUID;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequiredArgsConstructor
public class AdminContentController {

    private final FeedQueryService feedQueryService;
    private final FeedService feedService;

    @ResponseStatus(HttpStatus.OK)
    @GetMapping("/api/v1/admin/feeds")
    public PaginationResponse<AdminFeedResponse> getFeeds(
            @RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "20") int limit
    ) {
        return feedQueryService.getLatestFeeds(page, limit);
    }

    @ResponseStatus(HttpStatus.NO_CONTENT)
    @DeleteMapping("/api/v1/admin/feeds/{feedId}")
    public void deleteFeed(@PathVariable UUID feedId) {
        feedService.deleteFeed(feedId);
    }

    @ResponseStatus(HttpStatus.OK)
    @GetMapping("/api/v1/admin/comments")
    public PaginationResponse<AdminCommentResponse> getComments(
            @RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "20") int limit
    ) {
        return feedQueryService.getLatestComments(page, limit);
    }

    @ResponseStatus(HttpStatus.NO_CONTENT)
    @DeleteMapping("/api/v1/admin/comments/{commentId}")
    public void deleteComment(@PathVariable UUID commentId) {
        feedService.deleteComment(commentId);
    }
}
