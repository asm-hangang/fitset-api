package com.fitset.social.controller;

import com.fitset._common.dto.PaginationResponse;
import com.fitset.social.dto.CreateCommentRequest;
import com.fitset.social.dto.CreateCommentResponse;
import com.fitset.social.dto.CreatePostRequest;
import com.fitset.social.dto.CreatePostResponse;
import com.fitset.social.dto.PostDetailResponse;
import com.fitset.social.dto.PostSummaryResponse;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.Parameter;
import io.swagger.v3.oas.annotations.tags.Tag;
import java.util.UUID;

@Tag(name = "소셜", description = "피드·댓글·좋아요 API")
public interface SocialApi {

    @Operation(
            summary = "피드 조회",
            description = "모든 사용자의 게시글을 최신순으로 조회한다. page 를 올려 가며 다음 페이지를 잇고, hasNext 가 false 면 끝이다.")
    PaginationResponse<PostSummaryResponse> getPosts(
            UUID loginUserId,
            @Parameter(description = "0 부터 시작하는 페이지 번호") int page,
            @Parameter(description = "페이지당 개수 (1~100)") int limit
    );

    @Operation(summary = "게시글 상세 조회", description = "게시글과 댓글 전체를 조회한다.")
    PostDetailResponse getPost(
            UUID loginUserId,
            @Parameter(description = "게시글 ID", required = true) UUID postId
    );

    @Operation(
            summary = "게시글 작성",
            description = "본문과 선택적으로 본인 운동 기록을 붙여 게시글을 만들고 만들어진 식별자를 돌려준다. 프로필이 있어야 한다.")
    CreatePostResponse createPost(UUID loginUserId, CreatePostRequest request);

    @Operation(summary = "게시글 삭제", description = "게시글과 댓글·좋아요를 삭제한다. 본인 게시글만.")
    void deletePost(
            UUID loginUserId,
            @Parameter(description = "게시글 ID", required = true) UUID postId
    );

    @Operation(summary = "댓글 작성", description = "게시글에 댓글을 달고 만들어진 식별자를 돌려준다. 프로필이 있어야 한다.")
    CreateCommentResponse createComment(
            UUID loginUserId,
            @Parameter(description = "게시글 ID", required = true) UUID postId,
            CreateCommentRequest request
    );

    @Operation(summary = "댓글 삭제", description = "댓글 작성자 또는 게시글 작성자가 삭제할 수 있다.")
    void deleteComment(
            UUID loginUserId,
            @Parameter(description = "게시글 ID", required = true) UUID postId,
            @Parameter(description = "댓글 ID", required = true) UUID commentId
    );

    @Operation(summary = "좋아요", description = "게시글에 좋아요를 남긴다. 이미 눌렀으면 그대로 둔다.")
    void likePost(
            UUID loginUserId,
            @Parameter(description = "게시글 ID", required = true) UUID postId
    );

    @Operation(summary = "좋아요 취소", description = "게시글에 남긴 좋아요를 거둔다. 누른 적 없으면 그대로 둔다.")
    void unlikePost(
            UUID loginUserId,
            @Parameter(description = "게시글 ID", required = true) UUID postId
    );
}
