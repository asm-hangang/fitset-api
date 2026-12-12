package com.fitset.core.notification.repository;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.tuple;

import com.fitset.core.exercise.domain.Exercise;
import com.fitset.core.notification.domain.Notification;
import com.fitset.core.social.domain.Follow;
import com.fitset.core.support.RepositoryTestSupport;
import java.time.Instant;
import java.util.List;
import java.util.UUID;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;
import org.springframework.data.domain.PageRequest;

@DisplayName("알림 리포지토리")
class NotificationRepositoryTest extends RepositoryTestSupport {

    private final UUID me = UUID.randomUUID();
    private final UUID other = UUID.randomUUID();

    private List<Notification> myNotifications() {
        em.flush();
        em.clear();
        return notificationRepository
                .findAllByRecipientIdOrderByCreatedAtDescIdDesc(me, PageRequest.of(0, 20))
                .getContent();
    }

    @Nested
    @DisplayName("받은 알림을 조회할 때")
    class FindAllByRecipientId {

        @Test
        @DisplayName("남이 받은 알림은 빠진다")
        void excludesOthersNotifications() {
            UUID older = notificationRepository
                    .save(Notification.follow(new Follow(other, me)))
                    .getId();
            UUID newer = notificationRepository
                    .save(Notification.follow(new Follow(UUID.randomUUID(), me)))
                    .getId();
            notificationRepository.save(Notification.follow(new Follow(me, other)));

            assertThat(myNotifications()).extracting(Notification::getId).containsExactly(newer, older);
        }
    }

    @Nested
    @DisplayName("모두 읽음 처리할 때")
    class ReadAllByRecipientId {

        @Test
        @DisplayName("이미 읽은 알림과 남의 알림은 그대로다")
        void keepsAlreadyReadAndOthers() {
            Instant first = Instant.parse("2026-10-01T00:00:00Z");
            Instant second = Instant.parse("2026-10-02T00:00:00Z");
            UUID readBefore = notificationRepository
                    .save(Notification.follow(new Follow(other, me)))
                    .getId();
            notificationRepository.readAllByRecipientId(me, first);
            UUID unread = notificationRepository
                    .save(Notification.follow(new Follow(UUID.randomUUID(), me)))
                    .getId();
            notificationRepository.save(Notification.follow(new Follow(me, other)));

            notificationRepository.readAllByRecipientId(me, second);

            assertThat(myNotifications())
                    .extracting(Notification::getId, Notification::getReadAt)
                    .containsExactly(tuple(unread, second), tuple(readBefore, first));
            assertThat(notificationRepository.findAllByRecipientIdOrderByCreatedAtDescIdDesc(
                            other, PageRequest.of(0, 20)))
                    .allSatisfy(
                            notification -> assertThat(notification.isRead()).isFalse());
        }
    }

    @Nested
    @DisplayName("나와 관련된 알림을 지울 때")
    class DeleteAllInvolvingUser {

        @Test
        @DisplayName("나와 상관없는 알림은 남긴다")
        void keepsUnrelatedNotifications() {
            Exercise bench = saveBenchPress();
            UUID stranger = UUID.randomUUID();
            UUID myFeed = saveBenchFeed(me, bench);
            notificationRepository.save(Notification.follow(new Follow(other, me)));
            notificationRepository.save(Notification.follow(new Follow(me, other)));
            notificationRepository.save(
                    Notification.feedLike(feedRepository.findById(myFeed).orElseThrow(), stranger));
            UUID kept = notificationRepository
                    .save(Notification.follow(new Follow(stranger, other)))
                    .getId();

            notificationRepository.deleteAllInvolvingUser(me);
            em.flush();
            em.clear();

            assertThat(notificationRepository.findAllByRecipientIdOrderByCreatedAtDescIdDesc(
                            other, PageRequest.of(0, 20)))
                    .extracting(Notification::getId)
                    .containsExactly(kept);
            assertThat(myNotifications()).isEmpty();
        }
    }
}
