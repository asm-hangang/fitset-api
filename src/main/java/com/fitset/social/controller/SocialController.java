package com.fitset.social.controller;

import com.fitset._common.dto.PaginationResponse;
import com.fitset._config.LoginUser;
import com.fitset.social.dto.CreateCommentRequest;
import com.fitset.social.dto.CreateCommentResponse;
import com.fitset.social.dto.CreatePostRequest;
import com.fitset.social.dto.CreatePostResponse;
import com.fitset.social.dto.PostDetailResponse;
import com.fitset.social.dto.PostSummaryResponse;
import com.fitset.social.service.PostService;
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
public class SocialController implements SocialApi {

    private final PostService postService;

    @Override
    @ResponseStatus(HttpStatus.OK)
    @GetMapping("/api/v1/posts")
    public PaginationResponse<PostSummaryResponse> getPosts(
            @LoginUser UUID loginUserId,
            @RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "20") int limit
    ) {
        return postService.getPosts(loginUserId, page, limit);
    }

    @Override
    @ResponseStatus(HttpStatus.OK)
    @GetMapping("/api/v1/posts/{postId}")
    public PostDetailResponse getPost(
            @LoginUser UUID loginUserId,
            @PathVariable UUID postId
    ) {
        return postService.getPost(loginUserId, postId);
    }

    @Override
    @ResponseStatus(HttpStatus.CREATED)
    @PostMapping("/api/v1/posts")
    public CreatePostResponse createPost(
            @LoginUser UUID loginUserId,
            @Valid @RequestBody CreatePostRequest request
    ) {
        return new CreatePostResponse(postService.createPost(loginUserId, request));
    }

    @Override
    @ResponseStatus(HttpStatus.NO_CONTENT)
    @DeleteMapping("/api/v1/posts/{postId}")
    public void deletePost(
            @LoginUser UUID loginUserId,
            @PathVariable UUID postId
    ) {
        postService.deletePost(loginUserId, postId);
    }

    @Override
    @ResponseStatus(HttpStatus.CREATED)
    @PostMapping("/api/v1/posts/{postId}/comments")
    public CreateCommentResponse createComment(
            @LoginUser UUID loginUserId,
            @PathVariable UUID postId,
            @Valid @RequestBody CreateCommentRequest request
    ) {
        return new CreateCommentResponse(postService.createComment(loginUserId, postId, request));
    }

    @Override
    @ResponseStatus(HttpStatus.NO_CONTENT)
    @DeleteMapping("/api/v1/posts/{postId}/comments/{commentId}")
    public void deleteComment(
            @LoginUser UUID loginUserId,
            @PathVariable UUID postId,
            @PathVariable UUID commentId
    ) {
        postService.deleteComment(loginUserId, postId, commentId);
    }

    @Override
    @ResponseStatus(HttpStatus.NO_CONTENT)
    @PostMapping("/api/v1/posts/{postId}/likes")
    public void likePost(
            @LoginUser UUID loginUserId,
            @PathVariable UUID postId
    ) {
        postService.likePost(loginUserId, postId);
    }

    @Override
    @ResponseStatus(HttpStatus.NO_CONTENT)
    @DeleteMapping("/api/v1/posts/{postId}/likes")
    public void unlikePost(
            @LoginUser UUID loginUserId,
            @PathVariable UUID postId
    ) {
        postService.unlikePost(loginUserId, postId);
    }
}
