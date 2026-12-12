package com.fitset.admin.app.controller;

import static org.mockito.BDDMockito.given;
import static org.springframework.restdocs.mockmvc.RestDocumentationRequestBuilders.get;
import static org.springframework.restdocs.mockmvc.RestDocumentationRequestBuilders.put;
import static org.springframework.restdocs.payload.JsonFieldType.STRING;
import static org.springframework.restdocs.payload.PayloadDocumentation.fieldWithPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.epages.restdocs.apispec.ResourceSnippetParameters;
import com.fitset.admin.app.dto.AppConfigResponse;
import com.fitset.global.support.ApiDocumentTestSupport;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;

@DisplayName("관리자 앱 설정 API 문서")
class AdminAppConfigApiDocumentTest extends ApiDocumentTestSupport {

    private static final String TAG = "관리자 앱 설정";

    @Test
    @DisplayName("관리자 앱 설정 조회")
    void getAppConfig() throws Exception {
        given(adminAppConfigService.getAppConfig())
                .willReturn(new AppConfigResponse(
                        "1.2.0",
                        "1.2.0",
                        "https://play.google.com/store/apps/details?id=com.fitset.app",
                        "https://apps.apple.com/kr/app/fitset/id0000000000",
                        "더 나은 운동 기록을 위해 새 버전으로 업데이트해 주세요.",
                        "2026-10-23"));

        mockMvc.perform(get("/api/v1/admin/app-config").header(HttpHeaders.AUTHORIZATION, adminBearer()))
                .andExpect(status().isOk())
                .andDo(document(
                        "admin-app-config-get",
                        ResourceSnippetParameters.builder()
                                .tag(TAG)
                                .summary("앱 설정 조회")
                                .description("앱이 받는 설정과 같은 값. 아직 저장한 적 없으면 최소 버전 0.0.0·스토어 링크 null 인 기본값을 준다.")
                                .responseFields(
                                        fieldWithPath("androidMinVersion")
                                                .type(STRING)
                                                .description("안드로이드 최소 지원 버전"),
                                        fieldWithPath("iosMinVersion")
                                                .type(STRING)
                                                .description("iOS 최소 지원 버전"),
                                        fieldWithPath("androidStoreUrl")
                                                .type(STRING)
                                                .description("플레이 스토어 링크. 없으면 null")
                                                .optional(),
                                        fieldWithPath("iosStoreUrl")
                                                .type(STRING)
                                                .description("앱 스토어 링크. 없으면 null")
                                                .optional(),
                                        fieldWithPath("updateMessage")
                                                .type(STRING)
                                                .description("업데이트 안내 문구"),
                                        fieldWithPath("consentVersion")
                                                .type(STRING)
                                                .description("지금 동의 화면 판"))
                                .build()));
    }

    @Test
    @DisplayName("관리자 앱 설정 변경")
    void updateAppConfig() throws Exception {
        mockMvc.perform(
                        put("/api/v1/admin/app-config")
                                .header(HttpHeaders.AUTHORIZATION, adminBearer())
                                .contentType(MediaType.APPLICATION_JSON)
                                .content(
                                        """
                                {
                                  "androidMinVersion": "1.2.0",
                                  "iosMinVersion": "1.2.0",
                                  "androidStoreUrl": "https://play.google.com/store/apps/details?id=com.fitset.app",
                                  "iosStoreUrl": "https://apps.apple.com/kr/app/fitset/id0000000000",
                                  "updateMessage": "더 나은 운동 기록을 위해 새 버전으로 업데이트해 주세요.",
                                  "consentVersion": "2026-10-23"
                                }"""))
                .andExpect(status().isNoContent())
                .andDo(document(
                        "admin-app-config-update",
                        ResourceSnippetParameters.builder()
                                .tag(TAG)
                                .summary("앱 설정 변경")
                                .description("배포 없이 앱 설정을 통째로 바꾼다. 최소 버전을 올리면 그보다 낮은 앱은 다음에 켤 때 업데이트 안내에 막힌다.")
                                .requestFields(
                                        fieldWithPath("androidMinVersion")
                                                .type(STRING)
                                                .description("안드로이드 최소 지원 버전. 필수, major.minor.patch"),
                                        fieldWithPath("iosMinVersion")
                                                .type(STRING)
                                                .description("iOS 최소 지원 버전. 필수, major.minor.patch"),
                                        fieldWithPath("androidStoreUrl")
                                                .type(STRING)
                                                .description("플레이 스토어 링크(최대 500자). 생략하면 null")
                                                .optional(),
                                        fieldWithPath("iosStoreUrl")
                                                .type(STRING)
                                                .description("앱 스토어 링크(최대 500자). 생략하면 null")
                                                .optional(),
                                        fieldWithPath("updateMessage")
                                                .type(STRING)
                                                .description("업데이트 안내 문구. 필수, 최대 200자"),
                                        fieldWithPath("consentVersion")
                                                .type(STRING)
                                                .description(
                                                        "동의 화면(이용약관·처리방침) 판. 필수, 최대 20자. 바꾸면 이 판에 동의하지 않은 사용자는 다시 동의해야 하고 옛 판을 보내는 앱은 409 CONSENT_VERSION_OUTDATED 라, 새 약관을 담은 앱이 나온 뒤에 바꾼다"))
                                .build()));
    }
}
