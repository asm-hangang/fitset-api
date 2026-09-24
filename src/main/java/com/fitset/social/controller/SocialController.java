package com.fitset.social.controller;

import com.fitset._common.dto.PaginationResponse;
import com.fitset._config.LoginUser;
import com.fitset.social.dto.BlockedUserResponse;
import com.fitset.social.dto.CreateCommentRequest;
import com.fitset.social.dto.CreateCommentResponse;
import com.fitset.social.dto.CreateFeedRequest;
import com.fitset.social.dto.CreateFeedResponse;
import com.fitset.social.dto.FeedDetailResponse;
import com.fitset.social.dto.FeedSummaryResponse;
import com.fitset.social.dto.FollowUserResponse;
import com.fitset.social.dto.SocialProfileResponse;
import com.fitset.social.service.BlockService;
import com.fitset.social.service.FeedService;
import com.fitset.social.service.FollowService;
import com.fitset.social.service.SocialProfileService;
import jakarta.validation.Valid;
import java.util.UUID;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequiredArgsConstructor
public class SocialController implements SocialApi {

    private final FeedService feedService;
    private final FollowService followService;
    private final SocialProfileService socialProfileService;
    private final BlockService blockService;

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
    @GetMapping("/api/v1/users/{userId}/feeds")
    public PaginationResponse<FeedSummaryResponse> getUserFeeds(
            @LoginUser UUID loginUserId,
            @PathVariable UUID userId,
            @RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "20") int limit
    ) {
        return feedService.getUserFeeds(loginUserId, userId, page, limit);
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
    @ResponseStatus(HttpStatus.OK)
    @GetMapping("/api/v1/feeds/{feedId}/likes")
    public PaginationResponse<FollowUserResponse> getFeedLikers(
            @LoginUser UUID loginUserId,
            @PathVariable UUID feedId,
            @RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "20") int limit
    ) {
        return feedService.getLikers(loginUserId, feedId, page, limit);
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

    @Override
    @ResponseStatus(HttpStatus.NO_CONTENT)
    @PostMapping("/api/v1/feeds/{feedId}/comments/{commentId}/likes")
    public void likeComment(
            @LoginUser UUID loginUserId,
            @PathVariable UUID feedId,
            @PathVariable UUID commentId
    ) {
        feedService.likeComment(loginUserId, feedId, commentId);
    }

    @Override
    @ResponseStatus(HttpStatus.NO_CONTENT)
    @DeleteMapping("/api/v1/feeds/{feedId}/comments/{commentId}/likes")
    public void unlikeComment(
            @LoginUser UUID loginUserId,
            @PathVariable UUID feedId,
            @PathVariable UUID commentId
    ) {
        feedService.unlikeComment(loginUserId, feedId, commentId);
    }

    @Override
    @ResponseStatus(HttpStatus.OK)
    @GetMapping("/api/v1/users/{userId}/profile")
    public SocialProfileResponse getProfile(
            @LoginUser UUID loginUserId,
            @PathVariable UUID userId
    ) {
        return socialProfileService.getProfile(loginUserId, userId);
    }

    @Override
    @ResponseStatus(HttpStatus.OK)
    @GetMapping("/api/v1/users")
    public PaginationResponse<FollowUserResponse> getUsers(
            @LoginUser UUID loginUserId,
            @RequestParam String nickname,
            @RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "20") int limit
    ) {
        return followService.getUsers(loginUserId, nickname, page, limit);
    }

    @Override
    @ResponseStatus(HttpStatus.OK)
    @GetMapping("/api/v1/users/recommendations")
    public PaginationResponse<FollowUserResponse> getRecommendedUsers(
            @LoginUser UUID loginUserId,
            @RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "20") int limit
    ) {
        return followService.getRecommendedUsers(loginUserId, page, limit);
    }

    @Override
    @ResponseStatus(HttpStatus.NO_CONTENT)
    @PostMapping("/api/v1/users/{userId}/followers")
    public void createFollow(
            @LoginUser UUID loginUserId,
            @PathVariable UUID userId
    ) {
        followService.createFollow(loginUserId, userId);
    }

    @Override
    @ResponseStatus(HttpStatus.NO_CONTENT)
    @DeleteMapping("/api/v1/users/{userId}/followers")
    public void deleteFollow(
            @LoginUser UUID loginUserId,
            @PathVariable UUID userId
    ) {
        followService.deleteFollow(loginUserId, userId);
    }

    @Override
    @ResponseStatus(HttpStatus.OK)
    @GetMapping("/api/v1/users/{userId}/followers")
    public PaginationResponse<FollowUserResponse> getFollowers(
            @LoginUser UUID loginUserId,
            @PathVariable UUID userId,
            @RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "20") int limit
    ) {
        return followService.getFollowers(loginUserId, userId, page, limit);
    }

    @Override
    @ResponseStatus(HttpStatus.OK)
    @GetMapping("/api/v1/users/{userId}/followings")
    public PaginationResponse<FollowUserResponse> getFollowings(
            @LoginUser UUID loginUserId,
            @PathVariable UUID userId,
            @RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "20") int limit
    ) {
        return followService.getFollowings(loginUserId, userId, page, limit);
    }

    @Override
    @ResponseStatus(HttpStatus.OK)
    @GetMapping("/api/v1/users/me/blocks")
    public PaginationResponse<BlockedUserResponse> getBlocks(
            @LoginUser UUID loginUserId,
            @RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "20") int limit
    ) {
        return blockService.getBlocks(loginUserId, page, limit);
    }

    @Override
    @ResponseStatus(HttpStatus.NO_CONTENT)
    @PutMapping("/api/v1/users/me/blocks/{userId}")
    public void createBlock(
            @LoginUser UUID loginUserId,
            @PathVariable UUID userId
    ) {
        blockService.createBlock(loginUserId, userId);
    }

    @Override
    @ResponseStatus(HttpStatus.NO_CONTENT)
    @DeleteMapping("/api/v1/users/me/blocks/{userId}")
    public void deleteBlock(
            @LoginUser UUID loginUserId,
            @PathVariable UUID userId
    ) {
        blockService.deleteBlock(loginUserId, userId);
    }
}
