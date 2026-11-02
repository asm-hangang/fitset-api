package com.fitset.global.infra.mlmodel;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.test.web.client.match.MockRestRequestMatchers.method;
import static org.springframework.test.web.client.match.MockRestRequestMatchers.requestTo;
import static org.springframework.test.web.client.response.MockRestResponseCreators.withSuccess;

import com.fitset.domain.mlmodel.Platform;
import java.time.Instant;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;
import org.springframework.http.HttpMethod;
import org.springframework.http.MediaType;
import org.springframework.test.web.client.MockRestServiceServer;
import org.springframework.web.client.RestClient;

@DisplayName("ML 서버 클라이언트")
class MlServerClientTest {

    @Nested
    @DisplayName("플랫폼별 최신 모델을 물을 때")
    class GetLatestModel {

        @Test
        @DisplayName("소문자 플랫폼 경로와 배포 환경으로 물어 data 를 꺼낸다")
        void requestsWithLowercasePlatformAndEnvAndUnwrapsData() {
            // given
            RestClient.Builder builder = RestClient.builder().baseUrl("https://ml.test");
            MockRestServiceServer server = MockRestServiceServer.bindTo(builder).build();
            server.expect(requestTo("https://ml.test/api/v1/internal/ios/models/latest?env=dev"))
                    .andExpect(method(HttpMethod.GET))
                    .andRespond(withSuccess("""
                            {
                              "traceId": "b9f7de6553764cfeb5dc83940f35b674",
                              "data": {
                                "env": "dev",
                                "classifier": {
                                  "latestVersion": "v1.3",
                                  "modelUrl": "ios/v1.3/FitSet.mlpackage.zip",
                                  "metaUrl": "https://cdn.test/models/class-mapping.json",
                                  "updatedAt": "2026-09-26T09:00:00Z"
                                },
                                "phaseModels": [
                                  {
                                    "class": "PUSHUP",
                                    "latestVersion": "v1.1",
                                    "modelUrl": "ios/001_PUSHUP/v1.1/FitSetPhase.mlpackage.zip",
                                    "metaUrl": "ios/001_PUSHUP/v1.1/meta.json",
                                    "updatedAt": "2026-09-27T01:00:00Z"
                                  }
                                ]
                              }
                            }
                            """, MediaType.APPLICATION_JSON));

            // when
            LatestModels latestModels = new MlServerClient(builder.build(),
                    new MlModelProperties("https://ml.test", "dev", "fitset-models", "fitset-phase-models"))
                    .getLatestModels(Platform.IOS);

            // then
            server.verify();
            assertThat(latestModels.classifier().latestVersion()).isEqualTo("v1.3");
            assertThat(latestModels.classifier().updatedAt()).isEqualTo(Instant.parse("2026-09-26T09:00:00Z"));
            assertThat(latestModels.phaseModels()).singleElement()
                    .satisfies(phaseModel -> {
                        assertThat(phaseModel.exerciseClass()).isEqualTo("PUSHUP");
                        assertThat(phaseModel.metaUrl()).isEqualTo("ios/001_PUSHUP/v1.1/meta.json");
                    });
        }
    }
}
