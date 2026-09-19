package com.fitset.user.controller;

import com.fitset._resolver.LoginUser;
import com.fitset.common.dto.ListApiResponse;
import com.fitset.user.dto.BodyWeightHistoryResponse;
import com.fitset.user.dto.CreateBodyWeightHistoryRequest;
import com.fitset.user.dto.CreateBodyWeightHistoryResponse;
import com.fitset.user.service.BodyWeightHistoryService;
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
public class BodyWeightHistoryController implements BodyWeightHistoryApi {

    private final BodyWeightHistoryService bodyWeightHistoryService;

    @Override
    @ResponseStatus(HttpStatus.CREATED)
    @PostMapping(path = "/body-weight-logs", version = "1")
    public CreateBodyWeightHistoryResponse createBodyWeightHistory(
            @LoginUser UUID loginUserId,
            @Valid @RequestBody CreateBodyWeightHistoryRequest request
    ) {
        return new CreateBodyWeightHistoryResponse(
                bodyWeightHistoryService.createBodyWeightHistory(request.toNewBodyWeightHistory(loginUserId)));
    }

    @Override
    @ResponseStatus(HttpStatus.OK)
    @GetMapping(path = "/body-weight-logs", version = "1")
    public ListApiResponse<BodyWeightHistoryResponse> getBodyWeightHistories(@LoginUser UUID loginUserId) {
        return ListApiResponse.of(bodyWeightHistoryService.getBodyWeightHistories(loginUserId).stream()
                .map(BodyWeightHistoryResponse::from)
                .toList());
    }

    @Override
    @ResponseStatus(HttpStatus.NO_CONTENT)
    @DeleteMapping(path = "/body-weight-logs/{bodyWeightHistoryId}", version = "1")
    public void deleteBodyWeightHistory(
            @LoginUser UUID loginUserId,
            @PathVariable UUID bodyWeightHistoryId
    ) {
        bodyWeightHistoryService.deleteBodyWeightHistory(loginUserId, bodyWeightHistoryId);
    }
}
