package com.fitset.user.controller;

import com.fitset.auth.web.LoginUser;
import com.fitset.common.response.ApiResponse;
import com.fitset.user.dto.UserProfileRequest;
import com.fitset.user.dto.UserProfileResponse;
import com.fitset.user.service.UserProfileService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import java.net.URI;
import java.util.UUID;
import lombok.RequiredArgsConstructor;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@Tag(name = "사용자 프로필", description = "온보딩 프로필 조회·생성·수정 API")
@RestController
@RequestMapping("/users/me/profile")
@RequiredArgsConstructor
public class UserProfileController {

    private static final String PROFILE_LOCATION = "/api/v1/users/me/profile";

    private final UserProfileService userProfileService;

    @Operation(summary = "내 프로필 조회", description = "로그인 사용자의 프로필을 반환한다. 없으면 404(온보딩 미완료).")
    @GetMapping(version = "1")
    public ResponseEntity<ApiResponse<UserProfileResponse>> getProfile(@LoginUser UUID loginUserId) {
        return ResponseEntity.ok(ApiResponse.ok(userProfileService.getProfile(loginUserId)));
    }

    @Operation(summary = "프로필 생성(온보딩)", description = "온보딩 시 프로필을 생성한다. 1:1이므로 이미 존재하면 409.")
    @PostMapping(version = "1")
    public ResponseEntity<ApiResponse<UserProfileResponse>> createProfile(
            @LoginUser UUID loginUserId, @Valid @RequestBody UserProfileRequest request) {
        UserProfileResponse data = userProfileService.createProfile(loginUserId, request);
        return ResponseEntity.created(URI.create(PROFILE_LOCATION)).body(ApiResponse.ok(data));
    }

    @Operation(summary = "프로필 수정", description = "프로필 전체를 교체 수정한다.")
    @PutMapping(version = "1")
    public ResponseEntity<ApiResponse<UserProfileResponse>> replaceProfile(
            @LoginUser UUID loginUserId, @Valid @RequestBody UserProfileRequest request) {
        return ResponseEntity.ok(ApiResponse.ok(userProfileService.replaceProfile(loginUserId, request)));
    }
}
