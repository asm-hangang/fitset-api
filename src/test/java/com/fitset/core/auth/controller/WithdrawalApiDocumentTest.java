package com.fitset.core.auth.controller;

import static org.springframework.restdocs.mockmvc.RestDocumentationRequestBuilders.delete;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.epages.restdocs.apispec.ResourceSnippetParameters;
import com.fitset.global.support.ApiDocumentTestSupport;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.http.HttpHeaders;

@DisplayName("회원 탈퇴 API 문서")
class WithdrawalApiDocumentTest extends ApiDocumentTestSupport {

    private static final String TAG = "인증";

    @Test
    @DisplayName("회원 탈퇴")
    void withdraw() throws Exception {
        mockMvc.perform(delete("/api/v1/users/me").header(HttpHeaders.AUTHORIZATION, bearer()))
                .andExpect(status().isNoContent())
                .andDo(document(
                        "auth-withdraw",
                        ResourceSnippetParameters.builder()
                                .tag(TAG)
                                .summary("회원 탈퇴")
                                .description(
                                        "현재 사용자와 그 사용자의 프로필·운동 기록·루틴·체중·설정·피드·댓글·좋아요·팔로우·알림·토큰을 모두 지운다. "
                                                + "다른 사용자 피드에 단 댓글·좋아요와, 내 피드·댓글에 다른 사용자가 남긴 댓글·좋아요도 함께 지운다. "
                                                + "카카오 사용자는 서버가 카카오 연결 끊기(unlink)도 함께 하므로 앱에서 따로 부르지 않아도 된다. 되돌릴 수 없다. 본문 없이 204 로 답한다.")
                                .build()));
    }
}
