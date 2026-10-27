package com.fitset.api.mlmodel.client;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.test.web.client.match.MockRestRequestMatchers.method;
import static org.springframework.test.web.client.match.MockRestRequestMatchers.requestTo;
import static org.springframework.test.web.client.response.MockRestResponseCreators.withSuccess;

import com.fitset.core.domain.mlmodel.Platform;
import java.time.Instant;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;
import org.springframework.http.HttpMethod;
import org.springframework.http.MediaType;
import org.springframework.test.web.client.MockRestServiceServer;
import org.springframework.web.client.RestClient;

class MlServerClientTest {

    @Nested
    class ml_server_에_플랫폼별_최신_모델을_묻는다 {

        @Test
        void 소문자_플랫폼_경로와_배포_환경으로_물어_data_를_꺼낸다() {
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
