package com.fitset.core.auth.controller;

import static org.mockito.BDDMockito.given;
import static org.springframework.restdocs.mockmvc.RestDocumentationRequestBuilders.get;
import static org.springframework.restdocs.mockmvc.RestDocumentationRequestBuilders.put;
import static org.springframework.restdocs.payload.JsonFieldType.BOOLEAN;
import static org.springframework.restdocs.payload.JsonFieldType.STRING;
import static org.springframework.restdocs.payload.PayloadDocumentation.fieldWithPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.epages.restdocs.apispec.ResourceSnippetParameters;
import com.fitset.core.auth.dto.ConsentResponse;
import com.fitset.global.support.ApiDocumentTestSupport;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;

@DisplayName("동의 API 문서")
class ConsentApiDocumentTest extends ApiDocumentTestSupport {

    private static final String TAG = "인증";

    @Test
    @DisplayName("동의 상태 조회")
    void getConsents() throws Exception {
        given(consentService.getConsents(LOGIN_USER_ID))
                .willReturn(new ConsentResponse("2026-10-23", false, true, true, true, false));

        mockMvc.perform(get("/api/v1/users/me/consents").header(HttpHeaders.AUTHORIZATION, bearer()))
                .andExpect(status().isOk())
                .andDo(document(
                        "consent-get",
                        ResourceSnippetParameters.builder()
                                .tag(TAG)
                                .summary("가입 동의 상태 조회")
                                .description("항목별 현재 동의 여부와 동의 화면의 현재 버전을 준다. 설정 화면과 재동의 화면이 쓴다.")
                                .responseFields(
                                        fieldWithPath("version")
                                                .type(STRING)
                                                .description("동의 화면의 현재 버전. 동의를 보낼 때 그대로 돌려보낸다"),
                                        fieldWithPath("consentRequired")
                                                .type(BOOLEAN)
                                                .description("현재 버전에 다시 동의해야 하는지 여부"),
                                        fieldWithPath("ageOver14").type(BOOLEAN).description("[필수] 만 14세 이상"),
                                        fieldWithPath("terms").type(BOOLEAN).description("[필수] 이용약관"),
                                        fieldWithPath("sensitiveHealth")
                                                .type(BOOLEAN)
                                                .description("[필수] 건강 관련 민감정보 처리"),
                                        fieldWithPath("analytics").type(BOOLEAN).description("[선택] 이용 통계 수집"))
                                .build()));
    }

    @Test
    @DisplayName("동의 변경")
    void updateConsents() throws Exception {
        mockMvc.perform(
                        put("/api/v1/users/me/consents")
                                .header(HttpHeaders.AUTHORIZATION, bearer())
                                .contentType(MediaType.APPLICATION_JSON)
                                .content(
                                        """
                                {
                                  "version": "2026-10-23",
                                  "ageOver14": true,
                                  "terms": true,
                                  "sensitiveHealth": true,
                                  "analytics": true
                                }"""))
                .andExpect(status().isNoContent())
                .andDo(document(
                        "consent-update",
                        ResourceSnippetParameters.builder()
                                .tag(TAG)
                                .summary("가입 동의 변경")
                                .description(
                                        """
                                약관이 바뀌어 다시 동의하거나 선택 항목을 켜고 끌 때 쓴다. 네 항목을 모두 보내고, 바뀐 항목만 이력에 남는다.
                                필수 항목을 거부하면 403 CONSENT_REQUIRED, version 이 현재와 다르면 409 CONSENT_VERSION_OUTDATED.""")
                                .requestFields(
                                        fieldWithPath("version")
                                                .type(STRING)
                                                .description("동의 화면 버전. GET 의 version 과 같아야 한다"),
                                        fieldWithPath("ageOver14").type(BOOLEAN).description("[필수] 만 14세 이상. 참이어야 한다"),
                                        fieldWithPath("terms").type(BOOLEAN).description("[필수] 이용약관. 참이어야 한다"),
                                        fieldWithPath("sensitiveHealth")
                                                .type(BOOLEAN)
                                                .description("[필수] 건강 관련 민감정보 처리. 참이어야 한다"),
                                        fieldWithPath("analytics").type(BOOLEAN).description("[선택] 이용 통계 수집"))
                                .build()));
    }
}
