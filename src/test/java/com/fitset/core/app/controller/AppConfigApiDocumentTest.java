package com.fitset.core.app.controller;

import static org.mockito.BDDMockito.given;
import static org.springframework.restdocs.mockmvc.RestDocumentationRequestBuilders.get;
import static org.springframework.restdocs.payload.JsonFieldType.STRING;
import static org.springframework.restdocs.payload.PayloadDocumentation.fieldWithPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.epages.restdocs.apispec.ResourceSnippetParameters;
import com.fitset.core.app.dto.AppConfigResponse;
import com.fitset.global.support.ApiDocumentTestSupport;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

@DisplayName("앱 설정 API 문서")
class AppConfigApiDocumentTest extends ApiDocumentTestSupport {

    @Test
    @DisplayName("앱 설정 조회")
    void getAppConfig() throws Exception {
        given(appConfigService.getAppConfig())
                .willReturn(new AppConfigResponse(
                        "1.2.0",
                        "1.2.0",
                        "https://play.google.com/store/apps/details?id=com.fitset.app",
                        "https://apps.apple.com/kr/app/fitset/id0000000000",
                        "더 나은 운동 기록을 위해 새 버전으로 업데이트해 주세요.",
                        "2026-10-23"));

        mockMvc.perform(get("/api/v1/app-config"))
                .andExpect(status().isOk())
                .andDo(document(
                        "app-config-get",
                        ResourceSnippetParameters.builder()
                                .tag("앱 설정")
                                .summary("앱 설정 조회")
                                .description(
                                        """
                                인증 없이 받는 앱 설정. 앱이 켜질 때·앞으로 돌아올 때 한 번 묻는다.
                                내 버전이 플랫폼의 최소 지원 버전보다 낮으면 닫을 수 없는 업데이트 안내와 스토어 링크를 보여 주고, \
                                서버에 못 닿으면 그냥 진행한다. consentVersion 이 기기에 남긴 동의 판보다 높으면 동의 화면으로 보내고 \
                                PUT /api/v1/users/me/consents 로 기록한다.""")
                                .responseFields(
                                        fieldWithPath("androidMinVersion")
                                                .type(STRING)
                                                .description("안드로이드 최소 지원 버전(major.minor.patch). 제한이 없으면 0.0.0"),
                                        fieldWithPath("iosMinVersion")
                                                .type(STRING)
                                                .description("iOS 최소 지원 버전(major.minor.patch). 제한이 없으면 0.0.0"),
                                        fieldWithPath("androidStoreUrl")
                                                .type(STRING)
                                                .description("플레이 스토어 링크. 아직 없으면 null")
                                                .optional(),
                                        fieldWithPath("iosStoreUrl")
                                                .type(STRING)
                                                .description("앱 스토어 링크. 아직 없으면 null")
                                                .optional(),
                                        fieldWithPath("updateMessage")
                                                .type(STRING)
                                                .description("업데이트 안내 문구"),
                                        fieldWithPath("consentVersion")
                                                .type(STRING)
                                                .description("지금 동의 화면(이용약관·처리방침) 판. 동의를 보낼 때 그대로 돌려보낸다"))
                                .build()));
    }
}
