package com.fitset.core.domain.notification;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.tuple;

import com.fitset.core.domain.RepositoryTestSupport;
import com.fitset.core.domain.exercise.Exercise;
import com.fitset.core.domain.fixture.exercise.ExercisePersister;
import com.fitset.core.domain.fixture.notification.NotificationPersister;
import com.fitset.core.domain.fixture.social.FeedPersister;
import java.time.Instant;
import java.util.List;
import java.util.UUID;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.data.domain.PageRequest;

class NotificationRepositoryTest extends RepositoryTestSupport {

    @Autowired
    NotificationRepository notificationRepository;

    private final UUID me = UUID.randomUUID();
    private final UUID other = UUID.randomUUID();

    private List<Notification> 내_알림() {
        em.clear();
        return notificationRepository.findAllByRecipientIdOrderByCreatedAtDescIdDesc(me, PageRequest.of(0, 20)).getContent();
    }

    @Nested
    class 받은_알림은_최신순으로_준다 {

        @Test
        void 남이_받은_알림은_빠진다() {
            UUID older = NotificationPersister.persistFollowNotification(em, me, other);
            UUID newer = NotificationPersister.persistFollowNotification(em, me, UUID.randomUUID());
            NotificationPersister.persistFollowNotification(em, other, me);

            assertThat(내_알림()).extracting(Notification::getId).containsExactly(newer, older);
        }
    }

    @Nested
    class 모두_읽으면_안_읽은_내_알림에만_읽은_시각을_남긴다 {

        @Test
        void 이미_읽은_알림과_남의_알림은_그대로다() {
            Instant first = Instant.parse("2026-10-01T00:00:00Z");
            Instant second = Instant.parse("2026-10-02T00:00:00Z");
            UUID readBefore = NotificationPersister.persistFollowNotification(em, me, other);
            notificationRepository.readAllByRecipientId(me, first);
            UUID unread = NotificationPersister.persistFollowNotification(em, me, UUID.randomUUID());
            NotificationPersister.persistFollowNotification(em, other, me);

            notificationRepository.readAllByRecipientId(me, second);

            assertThat(내_알림())
                    .extracting(Notification::getId, Notification::getReadAt)
                    .containsExactly(
                            tuple(unread, second),
                            tuple(readBefore, first));
            assertThat(notificationRepository.findAllByRecipientIdOrderByCreatedAtDescIdDesc(other, PageRequest.of(0, 20)))
                    .allSatisfy(notification -> assertThat(notification.isRead()).isFalse());
        }
    }

    @Nested
    class 탈퇴하면_내가_받거나_보낸_알림과_내_피드_알림을_지운다 {

        @Test
        void 나와_상관없는_알림은_남긴다() {
            Exercise bench = ExercisePersister.persistBenchPress(em);
            UUID stranger = UUID.randomUUID();
            UUID myFeed = FeedPersister.persistBenchFeed(em, me, bench);
            NotificationPersister.persistFollowNotification(em, me, other);
            NotificationPersister.persistFollowNotification(em, other, me);
            NotificationPersister.persistFeedLikeNotification(em, myFeed, stranger);
            UUID kept = NotificationPersister.persistFollowNotification(em, other, stranger);

            notificationRepository.deleteAllInvolvingUser(me);
            em.clear();

            assertThat(notificationRepository.findAllByRecipientIdOrderByCreatedAtDescIdDesc(other, PageRequest.of(0, 20)))
                    .extracting(Notification::getId)
                    .containsExactly(kept);
            assertThat(내_알림()).isEmpty();
        }
    }
}
