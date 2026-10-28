package com.fitset.core.infra.mlmodel;

import static java.util.Objects.requireNonNull;

import com.fitset.core.domain.mlmodel.Platform;
import java.util.Locale;
import org.springframework.beans.factory.annotation.Qualifier;
import org.springframework.web.client.RestClient;

public class MlServerClient {

    private final RestClient restClient;
    private final String env;

    public MlServerClient(@Qualifier("mlServerRestClient") RestClient restClient, MlModelProperties properties) {
        this.restClient = restClient;
        this.env = properties.env();
    }

    public LatestModels getLatestModels(Platform platform) {
        Envelope envelope = restClient.get()
                .uri(uriBuilder -> uriBuilder.path("/api/v1/internal/{platform}/models/latest")
                        .queryParam("env", env)
                        .build(platform.name().toLowerCase(Locale.ROOT)))
                .retrieve()
                .body(Envelope.class);
        return requireNonNull(envelope).data();
    }

    private record Envelope(LatestModels data) {
    }
}
