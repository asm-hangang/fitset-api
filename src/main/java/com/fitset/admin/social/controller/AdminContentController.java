package com.fitset.admin.social.controller;

import com.fitset.admin.social.dto.CommentListResponse;
import com.fitset.admin.social.dto.FeedDetailResponse;
import com.fitset.admin.social.dto.FeedListResponse;
import com.fitset.admin.social.service.AdminContentService;
import com.fitset.global.common.PageQuery;
import java.util.UUID;
import lombok.RequiredArgsConstructor;
import org.jspecify.annotations.Nullable;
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

    private final AdminContentService adminContentService;

    @ResponseStatus(HttpStatus.OK)
    @GetMapping("/api/v1/admin/feeds")
    public FeedListResponse getFeeds(
            @RequestParam @Nullable UUID userId,
            @RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "20") int limit
    ) {
        return adminContentService.getFeeds(userId, PageQuery.of(page, limit));
    }

    @ResponseStatus(HttpStatus.OK)
    @GetMapping("/api/v1/admin/feeds/{feedId}")
    public FeedDetailResponse getFeed(@PathVariable UUID feedId) {
        return adminContentService.getFeed(feedId);
    }

    @ResponseStatus(HttpStatus.NO_CONTENT)
    @DeleteMapping("/api/v1/admin/feeds/{feedId}")
    public void deleteFeed(@PathVariable UUID feedId) {
        adminContentService.deleteFeed(feedId);
    }

    @ResponseStatus(HttpStatus.OK)
    @GetMapping("/api/v1/admin/comments")
    public CommentListResponse getComments(
            @RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "20") int limit
    ) {
        return adminContentService.getComments(PageQuery.of(page, limit));
    }

    @ResponseStatus(HttpStatus.NO_CONTENT)
    @DeleteMapping("/api/v1/admin/comments/{commentId}")
    public void deleteComment(@PathVariable UUID commentId) {
        adminContentService.deleteComment(commentId);
    }
}
