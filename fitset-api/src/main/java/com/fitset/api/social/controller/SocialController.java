package com.fitset.api.social.controller;

import com.fitset.api.config.LoginUser;
import com.fitset.api.social.controller.dto.CreateCommentRequest;
import com.fitset.api.social.usecase.CreateBlockUseCase;
import com.fitset.api.social.usecase.CreateCommentUseCase;
import com.fitset.api.social.usecase.CreateFollowUseCase;
import com.fitset.api.social.usecase.DeleteBlockUseCase;
import com.fitset.api.social.usecase.DeleteCommentUseCase;
import com.fitset.api.social.usecase.DeleteFollowUseCase;
import com.fitset.api.social.usecase.GetBlocksUseCase;
import com.fitset.api.social.usecase.GetFeedsUseCase;
import com.fitset.api.social.usecase.GetFollowersUseCase;
import com.fitset.api.social.usecase.GetFollowingsUseCase;
import com.fitset.api.social.usecase.GetRecommendedUsersUseCase;
import com.fitset.api.social.usecase.GetSocialProfileUseCase;
import com.fitset.api.social.usecase.GetUserFeedsUseCase;
import com.fitset.api.social.usecase.GetUsersUseCase;
import com.fitset.api.social.usecase.LikeCommentUseCase;
import com.fitset.api.social.usecase.LikeFeedUseCase;
import com.fitset.api.social.usecase.UnlikeCommentUseCase;
import com.fitset.api.social.usecase.UnlikeFeedUseCase;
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
public class SocialController {

    private final GetFeedsUseCase getFeedsUseCase;
    private final GetUserFeedsUseCase getUserFeedsUseCase;
    private final CreateCommentUseCase createCommentUseCase;
    private final DeleteCommentUseCase deleteCommentUseCase;
    private final LikeFeedUseCase likeFeedUseCase;
    private final UnlikeFeedUseCase unlikeFeedUseCase;
    private final LikeCommentUseCase likeCommentUseCase;
    private final UnlikeCommentUseCase unlikeCommentUseCase;
    private final GetSocialProfileUseCase getSocialProfileUseCase;
    private final GetUsersUseCase getUsersUseCase;
    private final GetRecommendedUsersUseCase getRecommendedUsersUseCase;
    private final CreateFollowUseCase createFollowUseCase;
    private final DeleteFollowUseCase deleteFollowUseCase;
    private final GetFollowersUseCase getFollowersUseCase;
    private final GetFollowingsUseCase getFollowingsUseCase;
    private final GetBlocksUseCase getBlocksUseCase;
    private final CreateBlockUseCase createBlockUseCase;
    private final DeleteBlockUseCase deleteBlockUseCase;

    @ResponseStatus(HttpStatus.OK)
    @GetMapping("/api/v1/feeds")
    public GetFeedsUseCase.Output getFeeds(
            @LoginUser UUID loginUserId,
            @RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "20") int limit
    ) {
        return getFeedsUseCase.execute(new GetFeedsUseCase.Input(loginUserId, page, limit));
    }

    @ResponseStatus(HttpStatus.OK)
    @GetMapping("/api/v1/users/{userId}/feeds")
    public GetUserFeedsUseCase.Output getUserFeeds(
            @LoginUser UUID loginUserId,
            @PathVariable UUID userId,
            @RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "20") int limit
    ) {
        return getUserFeedsUseCase.execute(new GetUserFeedsUseCase.Input(loginUserId, userId, page, limit));
    }

    @ResponseStatus(HttpStatus.CREATED)
    @PostMapping("/api/v1/feeds/{feedId}/comments")
    public CreateCommentUseCase.Output createComment(
            @LoginUser UUID loginUserId,
            @PathVariable UUID feedId,
            @Valid @RequestBody CreateCommentRequest request
    ) {
        return createCommentUseCase.execute(request.toInput(loginUserId, feedId));
    }

    @ResponseStatus(HttpStatus.NO_CONTENT)
    @DeleteMapping("/api/v1/feeds/{feedId}/comments/{commentId}")
    public void deleteComment(
            @LoginUser UUID loginUserId,
            @PathVariable UUID feedId,
            @PathVariable UUID commentId
    ) {
        deleteCommentUseCase.execute(new DeleteCommentUseCase.Input(loginUserId, feedId, commentId));
    }

    @ResponseStatus(HttpStatus.NO_CONTENT)
    @PostMapping("/api/v1/feeds/{feedId}/likes")
    public void likeFeed(
            @LoginUser UUID loginUserId,
            @PathVariable UUID feedId
    ) {
        likeFeedUseCase.execute(new LikeFeedUseCase.Input(loginUserId, feedId));
    }

    @ResponseStatus(HttpStatus.NO_CONTENT)
    @DeleteMapping("/api/v1/feeds/{feedId}/likes")
    public void unlikeFeed(
            @LoginUser UUID loginUserId,
            @PathVariable UUID feedId
    ) {
        unlikeFeedUseCase.execute(new UnlikeFeedUseCase.Input(loginUserId, feedId));
    }

    @ResponseStatus(HttpStatus.NO_CONTENT)
    @PostMapping("/api/v1/feeds/{feedId}/comments/{commentId}/likes")
    public void likeComment(
            @LoginUser UUID loginUserId,
            @PathVariable UUID feedId,
            @PathVariable UUID commentId
    ) {
        likeCommentUseCase.execute(new LikeCommentUseCase.Input(loginUserId, feedId, commentId));
    }

    @ResponseStatus(HttpStatus.NO_CONTENT)
    @DeleteMapping("/api/v1/feeds/{feedId}/comments/{commentId}/likes")
    public void unlikeComment(
            @LoginUser UUID loginUserId,
            @PathVariable UUID feedId,
            @PathVariable UUID commentId
    ) {
        unlikeCommentUseCase.execute(new UnlikeCommentUseCase.Input(loginUserId, feedId, commentId));
    }

    @ResponseStatus(HttpStatus.OK)
    @GetMapping("/api/v1/users/{userId}/profile")
    public GetSocialProfileUseCase.Output getProfile(
            @LoginUser UUID loginUserId,
            @PathVariable UUID userId
    ) {
        return getSocialProfileUseCase.execute(new GetSocialProfileUseCase.Input(loginUserId, userId));
    }

    @ResponseStatus(HttpStatus.OK)
    @GetMapping("/api/v1/users")
    public GetUsersUseCase.Output getUsers(
            @LoginUser UUID loginUserId,
            @RequestParam String nickname,
            @RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "20") int limit
    ) {
        return getUsersUseCase.execute(new GetUsersUseCase.Input(loginUserId, nickname, page, limit));
    }

    @ResponseStatus(HttpStatus.OK)
    @GetMapping("/api/v1/users/recommendations")
    public GetRecommendedUsersUseCase.Output getRecommendedUsers(
            @LoginUser UUID loginUserId,
            @RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "20") int limit
    ) {
        return getRecommendedUsersUseCase.execute(new GetRecommendedUsersUseCase.Input(loginUserId, page, limit));
    }

    @ResponseStatus(HttpStatus.NO_CONTENT)
    @PostMapping("/api/v1/users/{userId}/followers")
    public void createFollow(
            @LoginUser UUID loginUserId,
            @PathVariable UUID userId
    ) {
        createFollowUseCase.execute(new CreateFollowUseCase.Input(loginUserId, userId));
    }

    @ResponseStatus(HttpStatus.NO_CONTENT)
    @DeleteMapping("/api/v1/users/{userId}/followers")
    public void deleteFollow(
            @LoginUser UUID loginUserId,
            @PathVariable UUID userId
    ) {
        deleteFollowUseCase.execute(new DeleteFollowUseCase.Input(loginUserId, userId));
    }

    @ResponseStatus(HttpStatus.OK)
    @GetMapping("/api/v1/users/{userId}/followers")
    public GetFollowersUseCase.Output getFollowers(
            @LoginUser UUID loginUserId,
            @PathVariable UUID userId,
            @RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "20") int limit
    ) {
        return getFollowersUseCase.execute(new GetFollowersUseCase.Input(loginUserId, userId, page, limit));
    }

    @ResponseStatus(HttpStatus.OK)
    @GetMapping("/api/v1/users/{userId}/followings")
    public GetFollowingsUseCase.Output getFollowings(
            @LoginUser UUID loginUserId,
            @PathVariable UUID userId,
            @RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "20") int limit
    ) {
        return getFollowingsUseCase.execute(new GetFollowingsUseCase.Input(loginUserId, userId, page, limit));
    }

    @ResponseStatus(HttpStatus.OK)
    @GetMapping("/api/v1/users/me/blocks")
    public GetBlocksUseCase.Output getBlocks(
            @LoginUser UUID loginUserId,
            @RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "20") int limit
    ) {
        return getBlocksUseCase.execute(new GetBlocksUseCase.Input(loginUserId, page, limit));
    }

    @ResponseStatus(HttpStatus.NO_CONTENT)
    @PutMapping("/api/v1/users/me/blocks/{userId}")
    public void createBlock(
            @LoginUser UUID loginUserId,
            @PathVariable UUID userId
    ) {
        createBlockUseCase.execute(new CreateBlockUseCase.Input(loginUserId, userId));
    }

    @ResponseStatus(HttpStatus.NO_CONTENT)
    @DeleteMapping("/api/v1/users/me/blocks/{userId}")
    public void deleteBlock(
            @LoginUser UUID loginUserId,
            @PathVariable UUID userId
    ) {
        deleteBlockUseCase.execute(new DeleteBlockUseCase.Input(loginUserId, userId));
    }
}
