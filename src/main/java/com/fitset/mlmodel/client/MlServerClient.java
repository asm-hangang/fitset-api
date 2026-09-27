package com.fitset.mlmodel.client;

import com.fitset.mlmodel.domain.Platform;
import java.util.Locale;
import org.springframework.beans.factory.annotation.Qualifier;
import org.springframework.stereotype.Component;
import org.springframework.web.client.RestClient;

@Component
public class MlServerClient {

    private final RestClient restClient;

    public MlServerClient(@Qualifier("mlServerRestClient") RestClient restClient) {
        this.restClient = restClient;
    }

    public LatestModels getLatestModels(Platform platform) {
        return restClient.get()
                .uri("/api/v1/internal/{platform}/models/latest", platform.name().toLowerCase(Locale.ROOT))
                .retrieve()
                .body(Envelope.class)
                .data();
    }

    private record Envelope(LatestModels data) {
    }
}
