package com.fitset.social.controller;

import com.fitset._common.dto.PaginationResponse;
import com.fitset.social.dto.BlockedUserResponse;
import com.fitset.social.dto.CreateCommentRequest;
import com.fitset.social.dto.CreateCommentResponse;
import com.fitset.social.dto.CreateFeedRequest;
import com.fitset.social.dto.CreateFeedResponse;
import com.fitset.social.dto.FeedDetailResponse;
import com.fitset.social.dto.FeedSummaryResponse;
import com.fitset.social.dto.FollowUserResponse;
import com.fitset.social.dto.SocialProfileResponse;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.Parameter;
import io.swagger.v3.oas.annotations.tags.Tag;
import java.util.UUID;

@Tag(name = "소셜", description = "공유한 운동 기록 피드·댓글·좋아요·팔로우·차단 API")
public interface SocialApi {

    @Operation(
            summary = "피드 목록 조회",
            description = "내 피드와 내가 팔로우한 사용자의 피드를 최신순으로 조회한다. 팔로우한 사용자의 나만 보기 피드는 빠진다. 무게 숨기기 피드는 작성자가 아니면 totalVolume·maxWeight 가 null 이다. page 를 올려 가며 다음 페이지를 잇고, hasNext 가 false 면 끝이다.")
    PaginationResponse<FeedSummaryResponse> getFeeds(
            UUID loginUserId,
            @Parameter(description = "0 부터 시작하는 페이지 번호") int page,
            @Parameter(description = "페이지당 개수 (1~100)") int limit
    );

    @Operation(
            summary = "사용자 피드 목록 조회",
            description = "한 사용자가 공유한 운동 기록 중 내게 보이는 것을 최신순으로 조회한다. 본인이면 전부, 팔로워면 전체 공개·팔로워만, 그 밖에는 전체 공개만 보인다. 항목 모양은 피드 목록과 같다.")
    PaginationResponse<FeedSummaryResponse> getUserFeeds(
            UUID loginUserId,
            @Parameter(description = "사용자 ID", required = true) UUID userId,
            @Parameter(description = "0 부터 시작하는 페이지 번호") int page,
            @Parameter(description = "페이지당 개수 (1~100)") int limit
    );

    @Operation(summary = "피드 상세 조회", description = "피드와 댓글 전체를 조회한다. 댓글마다 좋아요 수와 내가 눌렀는지를 함께 준다. 공개 범위 밖이면 403.")
    FeedDetailResponse getFeed(
            UUID loginUserId,
            @Parameter(description = "피드 ID", required = true) UUID feedId
    );

    @Operation(
            summary = "운동 기록 공유",
            description = "본인 운동 기록을 피드에 올린다. 제목·지속 시간·총 중량·근육을 그 시점에 복사해 두므로 이후 기록이 바뀌어도 피드는 그대로다. 한 기록은 한 번만 공유할 수 있고, 프로필이 있어야 한다. 공개 범위를 비우면 전체 공개, 무게 숨기기를 비우면 보인다.")
    CreateFeedResponse createFeed(UUID loginUserId, CreateFeedRequest request);

    @Operation(summary = "피드 삭제", description = "피드와 댓글·좋아요를 삭제한다. 본인 피드만. 운동 기록은 남는다.")
    void deleteFeed(
            UUID loginUserId,
            @Parameter(description = "피드 ID", required = true) UUID feedId
    );

    @Operation(summary = "댓글 작성", description = "피드에 댓글을 달고 만들어진 식별자를 돌려준다. 프로필이 있어야 한다.")
    CreateCommentResponse createComment(
            UUID loginUserId,
            @Parameter(description = "피드 ID", required = true) UUID feedId,
            CreateCommentRequest request
    );

    @Operation(summary = "댓글 삭제", description = "댓글 작성자 또는 피드 작성자가 삭제할 수 있다.")
    void deleteComment(
            UUID loginUserId,
            @Parameter(description = "피드 ID", required = true) UUID feedId,
            @Parameter(description = "댓글 ID", required = true) UUID commentId
    );

    @Operation(
            summary = "좋아요 누른 사용자 목록",
            description = "피드에 좋아요를 누른 사람을 최근 누른 순으로 조회한다. 항목마다 팔로워 수와 내가 팔로우 중인지를 함께 준다. 나와 차단 관계인 사용자는 빠진다. 피드가 공개 범위 안이어야 한다.")
    PaginationResponse<FollowUserResponse> getFeedLikers(
            UUID loginUserId,
            @Parameter(description = "피드 ID", required = true) UUID feedId,
            @Parameter(description = "0 부터 시작하는 페이지 번호") int page,
            @Parameter(description = "페이지당 개수 (1~100)") int limit
    );

    @Operation(summary = "좋아요", description = "피드에 좋아요를 남긴다. 이미 눌렀으면 그대로 둔다. 프로필이 있어야 한다.")
    void likeFeed(
            UUID loginUserId,
            @Parameter(description = "피드 ID", required = true) UUID feedId
    );

    @Operation(summary = "좋아요 취소", description = "피드에 남긴 좋아요를 거둔다. 누른 적 없으면 그대로 둔다.")
    void unlikeFeed(
            UUID loginUserId,
            @Parameter(description = "피드 ID", required = true) UUID feedId
    );

    @Operation(summary = "댓글 좋아요", description = "댓글에 좋아요를 남긴다. 이미 눌렀으면 그대로 둔다. 프로필이 있어야 하고, 피드가 공개 범위 안이어야 한다.")
    void likeComment(
            UUID loginUserId,
            @Parameter(description = "피드 ID", required = true) UUID feedId,
            @Parameter(description = "댓글 ID", required = true) UUID commentId
    );

    @Operation(summary = "댓글 좋아요 취소", description = "댓글에 남긴 좋아요를 거둔다. 누른 적 없으면 그대로 둔다.")
    void unlikeComment(
            UUID loginUserId,
            @Parameter(description = "피드 ID", required = true) UUID feedId,
            @Parameter(description = "댓글 ID", required = true) UUID commentId
    );

    @Operation(
            summary = "사용자 프로필 조회",
            description = "다른 사용자의 프로필을 운동 수·팔로워 수·팔로잉 수, 내가 팔로우 중인지와 함께 조회한다. 운동 수는 공유 여부와 관계없이 그 사용자의 운동 기록 개수다. 주간 스트릭은 KST 월~일 한 주에 운동이 1회 이상 있는 주가 몇 주 연속인지다. 이번 주에 아직 운동이 없으면 지난주부터 센다.")
    SocialProfileResponse getProfile(
            UUID loginUserId,
            @Parameter(description = "사용자 ID", required = true) UUID userId
    );

    @Operation(
            summary = "사용자 검색",
            description = "닉네임에 검색어가 들어간 사용자를 닉네임순으로 조회한다. 나는 빠진다. 항목마다 팔로워 수와 내가 팔로우 중인지를 함께 준다. 검색어가 비면 400.")
    PaginationResponse<FollowUserResponse> getUsers(
            UUID loginUserId,
            @Parameter(description = "닉네임 검색어", required = true) String nickname,
            @Parameter(description = "0 부터 시작하는 페이지 번호") int page,
            @Parameter(description = "페이지당 개수 (1~100)") int limit
    );

    @Operation(
            summary = "추천 친구",
            description = "내가 아직 팔로우하지 않은 사용자를 팔로워 많은 순으로 조회한다. 나는 빠진다.")
    PaginationResponse<FollowUserResponse> getRecommendedUsers(
            UUID loginUserId,
            @Parameter(description = "0 부터 시작하는 페이지 번호") int page,
            @Parameter(description = "페이지당 개수 (1~100)") int limit
    );

    @Operation(
            summary = "팔로우",
            description = "사용자를 팔로우한다. 이미 팔로우했으면 그대로 둔다. 프로필이 있어야 하고, 자기 자신은 팔로우할 수 없다.")
    void createFollow(
            UUID loginUserId,
            @Parameter(description = "팔로우할 사용자 ID", required = true) UUID userId
    );

    @Operation(summary = "팔로우 취소", description = "사용자 팔로우를 거둔다. 팔로우한 적 없으면 그대로 둔다.")
    void deleteFollow(
            UUID loginUserId,
            @Parameter(description = "팔로우를 취소할 사용자 ID", required = true) UUID userId
    );

    @Operation(
            summary = "팔로워 목록",
            description = "사용자를 팔로우하는 사람을 최근 팔로우한 순으로 조회한다. 항목마다 팔로워 수와 내가 팔로우 중인지를 함께 준다.")
    PaginationResponse<FollowUserResponse> getFollowers(
            UUID loginUserId,
            @Parameter(description = "사용자 ID", required = true) UUID userId,
            @Parameter(description = "0 부터 시작하는 페이지 번호") int page,
            @Parameter(description = "페이지당 개수 (1~100)") int limit
    );

    @Operation(
            summary = "팔로잉 목록",
            description = "사용자가 팔로우하는 사람을 최근 팔로우한 순으로 조회한다. 항목마다 팔로워 수와 내가 팔로우 중인지를 함께 준다.")
    PaginationResponse<FollowUserResponse> getFollowings(
            UUID loginUserId,
            @Parameter(description = "사용자 ID", required = true) UUID userId,
            @Parameter(description = "0 부터 시작하는 페이지 번호") int page,
            @Parameter(description = "페이지당 개수 (1~100)") int limit
    );

    @Operation(
            summary = "차단한 사용자 목록",
            description = "내가 차단한 사용자를 최근 차단한 순으로 조회한다.")
    PaginationResponse<BlockedUserResponse> getBlocks(
            UUID loginUserId,
            @Parameter(description = "0 부터 시작하는 페이지 번호") int page,
            @Parameter(description = "페이지당 개수 (1~100)") int limit
    );

    @Operation(
            summary = "차단",
            description = "사용자를 차단한다. 이미 차단했으면 그대로 둔다. 서로의 팔로우를 끊고, 차단을 풀 때까지 양쪽 모두 "
                    + "상대의 프로필·피드를 볼 수 없고(404) 서로 팔로우·댓글·응원할 수 없다. 상대의 댓글은 피드 상세에서 빠지고, "
                    + "사용자 검색·추천 친구에서도 서로 빠진다. 자기 자신은 차단할 수 없다.")
    void createBlock(
            UUID loginUserId,
            @Parameter(description = "차단할 사용자 ID", required = true) UUID userId
    );

    @Operation(summary = "차단 해제", description = "사용자 차단을 푼다. 차단한 적 없으면 그대로 둔다. 끊긴 팔로우는 되살리지 않는다.")
    void deleteBlock(
            UUID loginUserId,
            @Parameter(description = "차단을 풀 사용자 ID", required = true) UUID userId
    );
}
