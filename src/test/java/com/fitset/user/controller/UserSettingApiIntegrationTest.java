package com.fitset.user.controller;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.fitset.ApiIntegrationTestSupport;
import java.util.UUID;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;

class UserSettingApiIntegrationTest extends ApiIntegrationTestSupport {

    private static final String SETTING = """
            {"restEndNotificationEnabled":false,"likeNotificationEnabled":false,"commentNotificationEnabled":true,"followNotificationEnabled":false,"defaultRest":120,"workoutAutoShareEnabled":true}""";

    @Nested
    class 사용자는_내_설정을_조회할_수_있다 {

        @Test
        void 저장한_적_없으면_기본값을_준다() throws Exception {
            mockMvc.perform(get("/api/v1/users/me/settings")
                            .header(HttpHeaders.AUTHORIZATION, bearer(UUID.randomUUID())))
                    .andExpect(status().isOk())
                    .andExpect(jsonPath("$.restEndNotificationEnabled").value(true))
                    .andExpect(jsonPath("$.likeNotificationEnabled").value(true))
                    .andExpect(jsonPath("$.commentNotificationEnabled").value(true))
                    .andExpect(jsonPath("$.followNotificationEnabled").value(true))
                    .andExpect(jsonPath("$.defaultRest").value(90))
                    .andExpect(jsonPath("$.workoutAutoShareEnabled").value(false));
        }
    }

    @Nested
    class 사용자는_내_설정을_수정할_수_있다 {

        @Test
        void 수정하면_204이고_조회에_반영된다() throws Exception {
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
                    .andExpect(jsonPath("$.defaultRest").value(120))
                    .andExpect(jsonPath("$.workoutAutoShareEnabled").value(true));
        }

        @Test
        void 여러_번_수정해도_설정은_한_건만_남는다() throws Exception {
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

        @Test
        void 기본_휴식_시간이_범위를_넘으면_400_INVALID_REQUEST() throws Exception {
            mockMvc.perform(put("/api/v1/users/me/settings")
                            .header(HttpHeaders.AUTHORIZATION, bearer(UUID.randomUUID()))
                            .contentType(MediaType.APPLICATION_JSON)
                            .content("""
                                    {"restEndNotificationEnabled":true,"likeNotificationEnabled":true,"commentNotificationEnabled":true,"followNotificationEnabled":true,"defaultRest":601,"workoutAutoShareEnabled":false}"""))
                    .andExpect(status().isBadRequest())
                    .andExpect(jsonPath("$.code").value("INVALID_REQUEST"));
        }
    }
}
