package com.fitset.core.notification.infra;

import com.google.firebase.messaging.FirebaseMessaging;
import com.google.firebase.messaging.FirebaseMessagingException;
import com.google.firebase.messaging.MessagingErrorCode;
import com.google.firebase.messaging.MulticastMessage;
import com.google.firebase.messaging.Notification;
import com.google.firebase.messaging.SendResponse;
import io.micrometer.core.instrument.MeterRegistry;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.stream.IntStream;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.jspecify.annotations.Nullable;

@Slf4j
@RequiredArgsConstructor
public class FcmClient {

    private static final Set<MessagingErrorCode> INVALID_TOKEN_CODES =
            Set.of(MessagingErrorCode.UNREGISTERED, MessagingErrorCode.INVALID_ARGUMENT);

    private final MeterRegistry meterRegistry;
    private final @Nullable FirebaseMessaging firebaseMessaging;

    public List<String> send(List<String> tokens, String title, String body, Map<String, String> data) {
        if (firebaseMessaging == null) {
            return List.of();
        }
        MulticastMessage multicast = MulticastMessage.builder()
                .addAllTokens(tokens)
                .setNotification(
                        Notification.builder().setTitle(title).setBody(body).build())
                .putAllData(data)
                .build();
        try {
            List<SendResponse> responses =
                    firebaseMessaging.sendEachForMulticast(multicast).getResponses();
            long failures = responses.stream()
                    .filter(response -> !response.isSuccessful())
                    .count();
            meterRegistry.counter("fitset.push.delivery.failure").increment(failures);
            return IntStream.range(0, tokens.size())
                    .filter(i -> !responses.get(i).isSuccessful()
                            && INVALID_TOKEN_CODES.contains(
                                    responses.get(i).getException().getMessagingErrorCode()))
                    .mapToObj(tokens::get)
                    .toList();
        } catch (FirebaseMessagingException e) {
            meterRegistry.counter("fitset.push.delivery.failure").increment(tokens.size());
            log.warn("FCM 발송 실패: {}", e.getMessage());
            return List.of();
        }
    }
}
