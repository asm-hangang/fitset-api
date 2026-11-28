package com.fitset.core.user.controller;

import com.fitset.core.user.dto.BodyWeightHistoryListResponse;
import com.fitset.core.user.dto.CreateBodyWeightHistoryRequest;
import com.fitset.core.user.dto.CreateBodyWeightHistoryResponse;
import com.fitset.core.user.service.BodyWeightService;
import com.fitset.global.security.LoginUser;
import jakarta.validation.Valid;
import java.util.UUID;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequiredArgsConstructor
public class BodyWeightController {

    private final BodyWeightService bodyWeightService;

    @ResponseStatus(HttpStatus.CREATED)
    @PostMapping("/api/v1/body-weight-logs")
    public CreateBodyWeightHistoryResponse createBodyWeightHistory(
            @LoginUser UUID loginUserId,
            @Valid @RequestBody CreateBodyWeightHistoryRequest request
    ) {
        return bodyWeightService.createBodyWeightHistory(loginUserId, request);
    }

    @ResponseStatus(HttpStatus.OK)
    @GetMapping("/api/v1/body-weight-logs")
    public BodyWeightHistoryListResponse getBodyWeightHistories(@LoginUser UUID loginUserId) {
        return bodyWeightService.getBodyWeightHistories(loginUserId);
    }

    @ResponseStatus(HttpStatus.NO_CONTENT)
    @DeleteMapping("/api/v1/body-weight-logs/{bodyWeightHistoryId}")
    public void deleteBodyWeightHistory(
            @LoginUser UUID loginUserId,
            @PathVariable UUID bodyWeightHistoryId
    ) {
        bodyWeightService.deleteBodyWeightHistory(loginUserId, bodyWeightHistoryId);
    }
}
