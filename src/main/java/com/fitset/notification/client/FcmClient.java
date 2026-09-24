package com.fitset.notification.client;

import com.fitset.notification.dto.PushMessage;
import com.google.firebase.messaging.FirebaseMessaging;
import com.google.firebase.messaging.FirebaseMessagingException;
import com.google.firebase.messaging.MessagingErrorCode;
import com.google.firebase.messaging.MulticastMessage;
import com.google.firebase.messaging.Notification;
import com.google.firebase.messaging.SendResponse;
import java.util.List;
import java.util.Set;
import java.util.stream.IntStream;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;

@Slf4j
@RequiredArgsConstructor
public class FcmClient {

    private static final Set<MessagingErrorCode> INVALID_TOKEN_CODES =
            Set.of(MessagingErrorCode.UNREGISTERED, MessagingErrorCode.INVALID_ARGUMENT);

    private final FirebaseMessaging firebaseMessaging;

    public List<String> send(List<String> tokens, PushMessage message) {
        if (firebaseMessaging == null) {
            return List.of();
        }
        MulticastMessage multicast = MulticastMessage.builder()
                .addAllTokens(tokens)
                .setNotification(Notification.builder()
                        .setTitle(message.title())
                        .setBody(message.body())
                        .build())
                .putAllData(message.data())
                .build();
        try {
            List<SendResponse> responses = firebaseMessaging.sendEachForMulticast(multicast).getResponses();
            return IntStream.range(0, tokens.size())
                    .filter(i -> !responses.get(i).isSuccessful()
                            && INVALID_TOKEN_CODES.contains(responses.get(i).getException().getMessagingErrorCode()))
                    .mapToObj(tokens::get)
                    .toList();
        } catch (FirebaseMessagingException e) {
            log.warn("FCM 발송 실패: {}", e.getMessage());
            return List.of();
        }
    }
}
