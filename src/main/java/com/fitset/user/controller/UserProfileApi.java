package com.fitset.user.controller;

import com.fitset.user.dto.CreateUserProfileRequest;
import com.fitset.user.dto.CreateUserProfileResponse;
import com.fitset.user.dto.UserProfileResponse;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import java.util.UUID;

@Tag(name = UserProfileApi.TAG, description = "프로필·체중 기록·기피 근육 조회·설정 API")
public interface UserProfileApi {

    String TAG = "사용자";

    @Operation(summary = "내 프로필 조회", description = "로그인 사용자의 프로필을 반환한다. 없으면 404(온보딩 미완료).")
    UserProfileResponse getProfile(UUID loginUserId);

    @Operation(
            summary = "프로필 생성(온보딩)",
            description = "온보딩 시 프로필을 만들고 만들어진 식별자를 돌려준다. 1:1 이므로 이미 존재하면 409.")
    CreateUserProfileResponse createProfile(UUID loginUserId, CreateUserProfileRequest request);

    @Operation(summary = "프로필 수정", description = "프로필 전체를 교체한다. 본문 없이 204 로 답한다.")
    void updateProfile(UUID loginUserId, CreateUserProfileRequest request);
}
