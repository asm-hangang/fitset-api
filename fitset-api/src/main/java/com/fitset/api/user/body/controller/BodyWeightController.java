package com.fitset.api.user.body.controller;

import com.fitset.api.config.LoginUser;
import com.fitset.api.user.body.CreateBodyWeightHistoryUseCase;
import com.fitset.api.user.body.DeleteBodyWeightHistoryUseCase;
import com.fitset.api.user.body.GetBodyWeightHistoriesUseCase;
import com.fitset.api.user.body.controller.dto.CreateBodyWeightHistoryRequest;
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

    private final CreateBodyWeightHistoryUseCase createBodyWeightHistoryUseCase;
    private final GetBodyWeightHistoriesUseCase getBodyWeightHistoriesUseCase;
    private final DeleteBodyWeightHistoryUseCase deleteBodyWeightHistoryUseCase;

    @ResponseStatus(HttpStatus.CREATED)
    @PostMapping("/api/v1/body-weight-logs")
    public CreateBodyWeightHistoryUseCase.Output createBodyWeightHistory(
            @LoginUser UUID loginUserId,
            @Valid @RequestBody CreateBodyWeightHistoryRequest request
    ) {
        return createBodyWeightHistoryUseCase.execute(request.toInput(loginUserId));
    }

    @ResponseStatus(HttpStatus.OK)
    @GetMapping("/api/v1/body-weight-logs")
    public GetBodyWeightHistoriesUseCase.Output getBodyWeightHistories(@LoginUser UUID loginUserId) {
        return getBodyWeightHistoriesUseCase.execute(new GetBodyWeightHistoriesUseCase.Input(loginUserId));
    }

    @ResponseStatus(HttpStatus.NO_CONTENT)
    @DeleteMapping("/api/v1/body-weight-logs/{bodyWeightHistoryId}")
    public void deleteBodyWeightHistory(
            @LoginUser UUID loginUserId,
            @PathVariable UUID bodyWeightHistoryId
    ) {
        deleteBodyWeightHistoryUseCase.execute(new DeleteBodyWeightHistoryUseCase.Input(loginUserId, bodyWeightHistoryId));
    }
}
