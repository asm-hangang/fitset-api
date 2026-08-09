package com.fitset.integration.monitoring;

import static org.assertj.core.api.Assertions.assertThat;

import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.test.web.server.LocalServerPort;

// 톰캣 스레드 메트릭은 실제 서블릿 컨테이너가 떠 있어야 나오므로 MockMvc 로는 검증할 수 없다.
@SpringBootTest(webEnvironment = SpringBootTest.WebEnvironment.RANDOM_PORT)
class TomcatMetricsIntegrationTest {

    @LocalServerPort
    int port;

    @Nested
    class 모니터링_시스템은_웹_계층_포화를_관측할_수_있다 {

        @Test
        void 톰캣_스레드_풀_메트릭이_노출된다() throws Exception {
            String metrics = get("/actuator/prometheus");

            assertThat(metrics)
                    .contains("tomcat_threads_busy_threads")
                    .contains("tomcat_threads_config_max_threads");
        }
    }

    private String get(String path) throws Exception {
        HttpRequest request =
                HttpRequest.newBuilder(URI.create("http://localhost:" + port + path)).build();
        return HttpClient.newHttpClient()
                .send(request, HttpResponse.BodyHandlers.ofString())
                .body();
    }
}
