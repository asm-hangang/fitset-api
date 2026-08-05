package com.fitset.user.controller;

import com.fitset.auth.web.LoginUser;
import com.fitset.common.response.ApiResponse;
import com.fitset.common.response.ListResponse;
import com.fitset.user.dto.AvoidedMuscleReplaceRequest;
import com.fitset.user.dto.AvoidedMuscleResponse;
import com.fitset.user.service.UserAvoidedMuscleService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import java.util.UUID;
import lombok.RequiredArgsConstructor;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@Tag(name = "기피 근육", description = "사용자 기피 근육 조회·설정 API")
@RestController
@RequestMapping("/users/me/avoided-muscles")
@RequiredArgsConstructor
public class AvoidedMuscleController {

    private final UserAvoidedMuscleService userAvoidedMuscleService;

    @Operation(summary = "기피 근육 조회", description = "사용자가 설정한 기피 근육 목록을 반환한다.")
    @GetMapping(version = "1")
    public ResponseEntity<ApiResponse<ListResponse<AvoidedMuscleResponse>>> getAvoidedMuscles(
            @LoginUser UUID loginUserId) {
        return ResponseEntity.ok(
                ApiResponse.ok(ListResponse.of(userAvoidedMuscleService.getAvoidedMuscles(loginUserId))));
    }

    @Operation(summary = "기피 근육 설정", description = "기피 근육 집합을 전체 교체한다(빈 배열=전체 해제).")
    @PutMapping(version = "1")
    public ResponseEntity<ApiResponse<ListResponse<AvoidedMuscleResponse>>> replaceAvoidedMuscles(
            @LoginUser UUID loginUserId, @Valid @RequestBody AvoidedMuscleReplaceRequest request) {
        return ResponseEntity.ok(ApiResponse.ok(
                ListResponse.of(userAvoidedMuscleService.replaceAvoidedMuscles(loginUserId, request))));
    }
}
