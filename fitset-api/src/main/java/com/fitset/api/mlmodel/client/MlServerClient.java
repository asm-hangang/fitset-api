package com.fitset.api.mlmodel.client;

import com.fitset.core.domain.mlmodel.Platform;
import java.util.Locale;
import org.springframework.beans.factory.annotation.Qualifier;
import org.springframework.stereotype.Component;
import org.springframework.web.client.RestClient;

@Component
public class MlServerClient {

    private final RestClient restClient;
    private final String env;

    public MlServerClient(@Qualifier("mlServerRestClient") RestClient restClient, MlModelProperties properties) {
        this.restClient = restClient;
        this.env = properties.env();
    }

    public LatestModels getLatestModels(Platform platform) {
        return restClient.get()
                .uri(uriBuilder -> uriBuilder.path("/api/v1/internal/{platform}/models/latest")
                        .queryParam("env", env)
                        .build(platform.name().toLowerCase(Locale.ROOT)))
                .retrieve()
                .body(Envelope.class)
                .data();
    }

    private record Envelope(LatestModels data) {
    }
}
