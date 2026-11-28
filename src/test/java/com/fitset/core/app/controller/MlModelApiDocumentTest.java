package com.fitset.core.app.controller;

import static com.epages.restdocs.apispec.ResourceDocumentation.parameterWithName;
import static org.mockito.BDDMockito.given;
import static org.springframework.restdocs.mockmvc.RestDocumentationRequestBuilders.get;
import static org.springframework.restdocs.payload.JsonFieldType.ARRAY;
import static org.springframework.restdocs.payload.JsonFieldType.BOOLEAN;
import static org.springframework.restdocs.payload.JsonFieldType.OBJECT;
import static org.springframework.restdocs.payload.JsonFieldType.STRING;
import static org.springframework.restdocs.payload.PayloadDocumentation.fieldWithPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.epages.restdocs.apispec.ResourceSnippetParameters;
import com.fitset.core.app.dto.LatestModelsResponse;
import com.fitset.core.support.ApiDocumentTestSupport;
import com.fitset.global.infra.mlmodel.Platform;
import java.time.Instant;
import java.util.List;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.http.HttpHeaders;

@DisplayName("ML 모델 API 문서")
class MlModelApiDocumentTest extends ApiDocumentTestSupport {

    private static final String TAG = "운동 인식 모델";
    private static final String PRESIGNED_QUERY =
            "?X-Amz-Algorithm=AWS4-HMAC-SHA256&X-Amz-Expires=3600&X-Amz-Signature=abc123";

    @Test
    @DisplayName("최신 모델 조회")
    void getLatestModels() throws Exception {
        given(mlModelService.getLatestModels(Platform.IOS, "v1.2", List.of("PUSHUP:v1.0", "SQUAT:v1.0")))
                .willReturn(new LatestModelsResponse(
                        new LatestModelsResponse.ClassifierResponse(
                                "v1.3",
                                "https://fitset-classifier.s3.ap-northeast-2.amazonaws.com/ios/v1.3/classifier.mlmodel"
                                        + PRESIGNED_QUERY,
                                "https://fitset-classifier.s3.ap-northeast-2.amazonaws.com/ios/v1.3/meta.json",
                                Instant.parse("2026-09-25T03:00:00Z"),
                                false),
                        List.of(new LatestModelsResponse.PhaseModelResponse(
                                "PUSHUP",
                                "v1.0",
                                "https://fitset-phase.s3.ap-northeast-2.amazonaws.com/ios/PUSHUP/v1.0/phase.mlmodel"
                                        + PRESIGNED_QUERY,
                                "https://fitset-phase.s3.ap-northeast-2.amazonaws.com/ios/PUSHUP/v1.0/meta.json"
                                        + PRESIGNED_QUERY,
                                Instant.parse("2026-09-20T03:00:00Z"),
                                true))));

        mockMvc.perform(get("/api/v1/models/latest")
                        .header(HttpHeaders.AUTHORIZATION, bearer())
                        .param("platform", "IOS")
                        .param("classifierVersion", "v1.2")
                        .param("phaseVersions", "PUSHUP:v1.0,SQUAT:v1.0"))
                .andExpect(status().isOk())
                .andDo(document(
                        "mlmodel-latest",
                        ResourceSnippetParameters.builder()
                                .tag(TAG)
                                .summary("최신 모델 조회")
                                .description(
                                        "종목 분류 모델과 종목별 랩카운팅 모델의 최신 버전과 내려받을 URL 을 조회한다. 모델 URL 과 랩카운팅 metaUrl 은 1시간 뒤 만료되는 presigned URL 이다. isUpToDate 는 보낸 버전이 최신 버전과 같은지이고, 보내지 않은 종목은 false 다.")
                                .queryParameters(
                                        parameterWithName("platform").description("플랫폼 (IOS·ANDROID). 필수"),
                                        parameterWithName("classifierVersion")
                                                .description(
                                                        "앱에 있는 분류 모델 버전 (예: v1.2). 생략하면 classifier.isUpToDate 는 false")
                                                .optional(),
                                        parameterWithName("phaseVersions")
                                                .description(
                                                        "앱에 있는 랩카운팅 모델 버전. 종목:버전 을 쉼표로 잇는다 (예: PUSHUP:v1.0,SQUAT:v1.0). 생략하면 모든 phaseModels[].isUpToDate 는 false")
                                                .optional())
                                .responseFields(
                                        fieldWithPath("classifier")
                                                .type(OBJECT)
                                                .description("종목 분류 모델. ML 서버에 없으면 null")
                                                .optional(),
                                        fieldWithPath("classifier.latestVersion")
                                                .type(STRING)
                                                .description("최신 버전"),
                                        fieldWithPath("classifier.modelUrl")
                                                .type(STRING)
                                                .description("모델 내려받기 URL (1시간 유효 presigned URL)"),
                                        fieldWithPath("classifier.metaUrl")
                                                .type(STRING)
                                                .description("메타데이터 URL (ML 서버가 준 값 그대로, presigned 아님)")
                                                .optional(),
                                        fieldWithPath("classifier.updatedAt")
                                                .type(STRING)
                                                .description("최신 버전이 올라온 시각"),
                                        fieldWithPath("classifier.isUpToDate")
                                                .type(BOOLEAN)
                                                .description("보낸 classifierVersion 이 최신 버전과 같은지"),
                                        fieldWithPath("phaseModels").type(ARRAY).description("종목별 랩카운팅 모델"),
                                        fieldWithPath("phaseModels[].class")
                                                .type(STRING)
                                                .description("종목 분류 이름 (예: PUSHUP)"),
                                        fieldWithPath("phaseModels[].latestVersion")
                                                .type(STRING)
                                                .description("최신 버전"),
                                        fieldWithPath("phaseModels[].modelUrl")
                                                .type(STRING)
                                                .description("모델 내려받기 URL (1시간 유효 presigned URL)"),
                                        fieldWithPath("phaseModels[].metaUrl")
                                                .type(STRING)
                                                .description("메타데이터 내려받기 URL (1시간 유효 presigned URL)"),
                                        fieldWithPath("phaseModels[].updatedAt")
                                                .type(STRING)
                                                .description("최신 버전이 올라온 시각"),
                                        fieldWithPath("phaseModels[].isUpToDate")
                                                .type(BOOLEAN)
                                                .description("phaseVersions 에 보낸 이 종목 버전이 최신 버전과 같은지. 보내지 않았으면 false"))
                                .build()));
    }
}
