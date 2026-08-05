package com.fitset.user.controller;

import com.fitset.auth.web.LoginUser;
import com.fitset.common.response.ApiResponse;
import com.fitset.common.response.ListResponse;
import com.fitset.user.dto.BodyWeightLogCreateRequest;
import com.fitset.user.dto.BodyWeightLogResponse;
import com.fitset.user.service.BodyWeightLogService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.Parameter;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import java.net.URI;
import java.util.UUID;
import lombok.RequiredArgsConstructor;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@Tag(name = "체중 기록", description = "신체(체중) 기록 생성·조회·삭제 API")
@RestController
@RequestMapping("/body-weight-logs")
@RequiredArgsConstructor
public class BodyWeightLogController {

    private final BodyWeightLogService bodyWeightLogService;

    @Operation(summary = "체중 기록 생성", description = "체중 측정값을 기록한다.")
    @PostMapping(version = "1")
    public ResponseEntity<ApiResponse<BodyWeightLogResponse>> createLog(
            @LoginUser UUID loginUserId, @Valid @RequestBody BodyWeightLogCreateRequest request) {
        BodyWeightLogResponse data = bodyWeightLogService.createLog(loginUserId, request);
        return ResponseEntity.created(URI.create("/api/v1/body-weight-logs/" + data.id()))
                .body(ApiResponse.ok(data));
    }

    @Operation(summary = "체중 기록 목록", description = "본인 체중 기록 전건을 측정일 최신순으로 조회한다.")
    @GetMapping(version = "1")
    public ResponseEntity<ApiResponse<ListResponse<BodyWeightLogResponse>>> getLogs(@LoginUser UUID loginUserId) {
        return ResponseEntity.ok(ApiResponse.ok(ListResponse.of(bodyWeightLogService.getLogs(loginUserId))));
    }

    @Operation(summary = "체중 기록 삭제", description = "체중 기록 1건을 삭제한다. 본인 소유만.")
    @DeleteMapping(path = "/{bodyWeightLogId}", version = "1")
    public ResponseEntity<Void> deleteLog(
            @LoginUser UUID loginUserId,
            @Parameter(description = "체중 기록 ID", required = true) @PathVariable UUID bodyWeightLogId) {
        bodyWeightLogService.deleteLog(loginUserId, bodyWeightLogId);
        return ResponseEntity.noContent().build();
    }
}
