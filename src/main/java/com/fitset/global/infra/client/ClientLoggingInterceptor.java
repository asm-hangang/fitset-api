package com.fitset.global.infra.client;

import java.io.IOException;
import lombok.extern.slf4j.Slf4j;
import org.springframework.http.HttpRequest;
import org.springframework.http.client.ClientHttpRequestExecution;
import org.springframework.http.client.ClientHttpRequestInterceptor;
import org.springframework.http.client.ClientHttpResponse;

@Slf4j
public class ClientLoggingInterceptor implements ClientHttpRequestInterceptor {

    @Override
    public ClientHttpResponse intercept(HttpRequest request, byte[] body, ClientHttpRequestExecution execution)
            throws IOException {
        long startedAt = System.currentTimeMillis();
        try {
            ClientHttpResponse response = execution.execute(request, body);
            log.info(
                    "client {} {} {} {}ms",
                    request.getMethod(),
                    request.getURI(),
                    response.getStatusCode().value(),
                    System.currentTimeMillis() - startedAt);
            return response;
        } catch (IOException e) {
            log.warn(
                    "client {} {} failed {}ms: {}",
                    request.getMethod(),
                    request.getURI(),
                    System.currentTimeMillis() - startedAt,
                    e.getMessage());
            throw e;
        }
    }
}
