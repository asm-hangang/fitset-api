package com.fitset.integration.monitoring;

import static org.hamcrest.Matchers.containsString;
import static org.hamcrest.Matchers.not;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.content;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.test.web.servlet.MockMvc;

// 요청 타이머는 필터 체인이 기록하므로 수동 구성 대신 실제 필터가 등록된 MockMvc 를 쓴다.
@SpringBootTest
@AutoConfigureMockMvc
class MonitoringIntegrationTest {

    @Autowired
    MockMvc mockMvc;

    @Nested
    class 모니터링_시스템은_애플리케이션_상태를_수집할_수_있다 {

        @Test
        void 헬스체크_엔드포인트는_UP을_반환한다() throws Exception {
            mockMvc.perform(get("/actuator/health"))
                    .andExpect(status().isOk())
                    .andExpect(jsonPath("$.status").value("UP"));
        }

        @Test
        void 프로메테우스_엔드포인트는_공통_태그가_포함된_메트릭을_반환한다() throws Exception {
            mockMvc.perform(get("/actuator/prometheus"))
                    .andExpect(status().isOk())
                    .andExpect(content().string(containsString("jvm_memory_used_bytes")))
                    .andExpect(content().string(containsString("application=\"fitset-api\"")))
                    .andExpect(content().string(containsString("environment=\"test\"")));
        }

        @Test
        void 요청_응답시간은_분위수_계산용_히스토그램_버킷으로_노출된다() throws Exception {
            mockMvc.perform(get("/api/v1/exercises")).andExpect(status().isOk());

            mockMvc.perform(get("/actuator/prometheus"))
                    .andExpect(status().isOk())
                    .andExpect(content().string(containsString("http_server_requests_seconds_bucket")))
                    .andExpect(content().string(containsString("uri=\"/api/v{version}/exercises\"")))
                    .andExpect(content().string(containsString("le=\"+Inf\"")));
        }

        @Test
        void 액추에이터_요청은_응답시간_통계에서_제외된다() throws Exception {
            mockMvc.perform(get("/actuator/health")).andExpect(status().isOk());

            mockMvc.perform(get("/actuator/prometheus"))
                    .andExpect(status().isOk())
                    .andExpect(content().string(not(containsString("uri=\"/actuator/health\""))))
                    .andExpect(content().string(not(containsString("uri=\"/actuator/prometheus\""))));
        }
    }
}
