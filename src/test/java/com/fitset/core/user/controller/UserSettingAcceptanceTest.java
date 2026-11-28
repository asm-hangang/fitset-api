package com.fitset.core.user.controller;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.fitset.core.support.AcceptanceTestSupport;
import java.util.UUID;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;

@DisplayName("사용자 설정 관련 기능")
class UserSettingAcceptanceTest extends AcceptanceTestSupport {

    private static final String SETTING = """
            {"restEndNotificationEnabled":false,"likeNotificationEnabled":false,"commentNotificationEnabled":true,"followNotificationEnabled":false,"defaultRest":120}""";

    @Test
    @DisplayName("설정을 저장한 적 없으면 기본값을 준다")
    void getSettingsWhenNeverSaved() throws Exception {
        mockMvc.perform(get("/api/v1/users/me/settings")
                        .header(HttpHeaders.AUTHORIZATION, bearer(UUID.randomUUID())))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.restEndNotificationEnabled").value(true))
                .andExpect(jsonPath("$.likeNotificationEnabled").value(true))
                .andExpect(jsonPath("$.commentNotificationEnabled").value(true))
                .andExpect(jsonPath("$.followNotificationEnabled").value(true))
                .andExpect(jsonPath("$.defaultRest").value(90));
    }

    @Test
    @DisplayName("설정을 수정하면 204 이고 조회에 반영된다")
    void updateSettings() throws Exception {
        // given
        UUID me = UUID.randomUUID();

        // when
        mockMvc.perform(put("/api/v1/users/me/settings")
                        .header(HttpHeaders.AUTHORIZATION, bearer(me))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(SETTING))
                .andExpect(status().isNoContent());

        // then
        mockMvc.perform(get("/api/v1/users/me/settings")
                        .header(HttpHeaders.AUTHORIZATION, bearer(me)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.restEndNotificationEnabled").value(false))
                .andExpect(jsonPath("$.likeNotificationEnabled").value(false))
                .andExpect(jsonPath("$.commentNotificationEnabled").value(true))
                .andExpect(jsonPath("$.followNotificationEnabled").value(false))
                .andExpect(jsonPath("$.defaultRest").value(120));
    }

    @Test
    @DisplayName("여러 번 수정해도 설정은 한 건만 남는다")
    void updateSettingsTwice() throws Exception {
        // given
        UUID me = UUID.randomUUID();

        // when
        for (int i = 0; i < 2; i++) {
            mockMvc.perform(put("/api/v1/users/me/settings")
                            .header(HttpHeaders.AUTHORIZATION, bearer(me))
                            .contentType(MediaType.APPLICATION_JSON)
                            .content(SETTING))
                    .andExpect(status().isNoContent());
        }

        // then
        em.flush();
        em.clear();
        assertThat(em.createQuery("select count(s) from UserSetting s", Long.class).getSingleResult())
                .isOne();
    }
}
