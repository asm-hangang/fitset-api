package com.fitset.workout.controller;

import com.fitset._resolver.LoginUser;
import com.fitset.common.dto.ApiResponse;
import com.fitset.workout.dto.PersonalRecordResponse;
import com.fitset.workout.service.PersonalRecordService;
import java.util.UUID;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequiredArgsConstructor
public class PersonalRecordController implements PersonalRecordApi {

    private final PersonalRecordService personalRecordService;

    // 기록이 없어도 200 에 data: null 로 답한다. 응답을 통째로 비우면 본문 자체가 사라져 ApiResponse 를 직접 만든다.
    @Override
    @ResponseStatus(HttpStatus.OK)
    @GetMapping(path = "/exercises/{exerciseId}/personal-record", version = "1")
    public ApiResponse<PersonalRecordResponse> getPersonalRecord(
            @LoginUser UUID loginUserId,
            @PathVariable UUID exerciseId
    ) {
        return ApiResponse.ok(personalRecordService.getPersonalRecord(loginUserId, exerciseId)
                .map(PersonalRecordResponse::of)
                .orElse(null));
    }
}
