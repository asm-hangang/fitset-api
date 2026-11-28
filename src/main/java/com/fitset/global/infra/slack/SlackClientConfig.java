package com.fitset.global.infra.slack;

import com.fitset.core.report.infra.SlackReportNotifier;
import com.fitset.core.user.infra.SlackSignupNotifier;
import java.time.Duration;
import org.springframework.boot.context.properties.EnableConfigurationProperties;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.context.annotation.Import;
import org.springframework.http.client.SimpleClientHttpRequestFactory;
import org.springframework.web.client.RestClient;

@Import({SlackErrorNotifier.class, SlackReportNotifier.class, SlackSignupNotifier.class})
@EnableConfigurationProperties(SlackProperties.class)
@Configuration(proxyBeanMethods = false)
public class SlackClientConfig {

    private static final Duration CONNECT_TIMEOUT = Duration.ofSeconds(2);
    private static final Duration READ_TIMEOUT = Duration.ofSeconds(3);

    @Bean
    public RestClient slackRestClient() {
        SimpleClientHttpRequestFactory factory = new SimpleClientHttpRequestFactory();
        factory.setConnectTimeout(CONNECT_TIMEOUT);
        factory.setReadTimeout(READ_TIMEOUT);
        return RestClient.builder().requestFactory(factory).build();
    }
}
