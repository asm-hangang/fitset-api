package com.fitset.user.controller;

import com.fitset._common.dto.ListApiResponse;
import com.fitset.user.dto.AvoidedMuscleResponse;
import com.fitset.user.dto.FavoriteExerciseResponse;
import com.fitset.user.dto.BodyWeightHistoryResponse;
import com.fitset.user.dto.CreateBodyWeightHistoryRequest;
import com.fitset.user.dto.CreateBodyWeightHistoryResponse;
import com.fitset.user.dto.CreateUserProfileRequest;
import com.fitset.user.dto.CreateUserProfileResponse;
import com.fitset.user.dto.UpdateUserProfileRequest;
import com.fitset.user.dto.UpdateAvoidedMusclesRequest;
import com.fitset.user.dto.UpdateUserSettingRequest;
import com.fitset.user.dto.UserProfileResponse;
import com.fitset.user.dto.UserSettingResponse;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.Parameter;
import io.swagger.v3.oas.annotations.tags.Tag;
import java.util.UUID;

@Tag(name = "사용자", description = "프로필·체중 기록·기피 근육·사용자 설정 조회·설정 API")
public interface UserApi {

    @Operation(summary = "내 프로필 조회", description = "로그인 사용자의 프로필을 반환한다. 없으면 404(온보딩 미완료).")
    UserProfileResponse getProfile(UUID loginUserId);

    @Operation(
            summary = "프로필 생성(온보딩)",
            description = "온보딩 시 프로필을 만들고 만들어진 식별자를 돌려준다. 함께 받은 체중은 지금 시각의 체중 기록으로 남긴다. 1:1 이므로 이미 존재하면 409.")
    CreateUserProfileResponse createProfile(UUID loginUserId, CreateUserProfileRequest request);

    @Operation(summary = "프로필 수정", description = "프로필 전체를 교체한다. 체중은 받지 않는다(체중 기록 API 로 남긴다). 본문 없이 204 로 답한다.")
    void updateProfile(UUID loginUserId, UpdateUserProfileRequest request);

    @Operation(summary = "체중 기록 생성", description = "체중 측정값을 기록하고 만들어진 식별자를 돌려준다.")
    CreateBodyWeightHistoryResponse createBodyWeightHistory(UUID loginUserId, CreateBodyWeightHistoryRequest request);

    @Operation(summary = "체중 기록 목록", description = "본인 체중 기록 전건을 측정일 최신순으로 조회한다.")
    ListApiResponse<BodyWeightHistoryResponse> getBodyWeightHistories(UUID loginUserId);

    @Operation(summary = "체중 기록 삭제", description = "체중 기록 1건을 삭제한다. 본인 소유만.")
    void deleteBodyWeightHistory(
            UUID loginUserId,
            @Parameter(description = "체중 기록 ID", required = true) UUID bodyWeightHistoryId
    );

    @Operation(summary = "즐겨찾기한 종목 조회", description = "즐겨찾기한 종목을 최근 추가한 순으로 반환한다.")
    ListApiResponse<FavoriteExerciseResponse> getFavoriteExercises(UUID loginUserId);

    @Operation(summary = "종목 즐겨찾기", description = "종목을 즐겨찾기에 추가한다. 이미 있으면 그대로 둔다. 본문 없이 204 로 답한다.")
    void addFavoriteExercise(
            UUID loginUserId,
            @Parameter(description = "종목 ID", required = true) UUID exerciseId
    );

    @Operation(summary = "종목 즐겨찾기 해제", description = "종목을 즐겨찾기에서 뺀다. 없으면 그대로 둔다. 본문 없이 204 로 답한다.")
    void removeFavoriteExercise(
            UUID loginUserId,
            @Parameter(description = "종목 ID", required = true) UUID exerciseId
    );

    @Operation(summary = "기피 근육 조회", description = "사용자가 설정한 기피 근육 목록을 반환한다.")
    ListApiResponse<AvoidedMuscleResponse> getAvoidedMuscles(UUID loginUserId);

    @Operation(
            summary = "기피 근육 설정",
            description = "기피 근육 집합을 전체 교체한다(빈 배열=전체 해제). 본문 없이 204 로 답한다.")
    void updateAvoidedMuscles(UUID loginUserId, UpdateAvoidedMusclesRequest request);

    @Operation(
            summary = "내 설정 조회",
            description = "알림 켜기·끄기, 기본 휴식 시간(초), 운동 기록 자동 공유 설정을 반환한다. 한 번도 저장하지 않았으면 기본값(알림 모두 켬, 휴식 90초, 자동 공유 끔)을 준다.")
    UserSettingResponse getSetting(UUID loginUserId);

    @Operation(
            summary = "내 설정 수정",
            description = "설정 전체를 교체한다. socialNotificationEnabled 는 응원·댓글·댓글 좋아요·팔로우 알림을 함께 켜고 끈다. 기본 휴식 시간은 0~600초. 본문 없이 204 로 답한다.")
    void updateSetting(UUID loginUserId, UpdateUserSettingRequest request);
}
