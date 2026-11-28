package com.fitset.global.infra.slack;

import com.fitset.global.exception.code.ErrorCode;
import jakarta.servlet.http.HttpServletRequest;
import lombok.RequiredArgsConstructor;
import org.slf4j.MDC;

@RequiredArgsConstructor
public class SlackErrorNotifier {

    private static final String TRACE_ID_KEY = "dd.trace_id";

    private final SlackProperties properties;
    private final SlackWebhookClient slackWebhookClient;

    public void notify(ErrorCode code, Exception e, HttpServletRequest request) {
        String text = ":rotating_light: *%s* `%s %s`\n```%s```\ntrace_id: %s"
                .formatted(code.name(), request.getMethod(), request.getRequestURI(), e, MDC.get(TRACE_ID_KEY));
        slackWebhookClient.send(properties.errorWebhookUrl(), text);
    }
}
