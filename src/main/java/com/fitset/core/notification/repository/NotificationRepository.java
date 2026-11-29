package com.fitset.core.notification.repository;

import com.fitset.core.notification.domain.Notification;
import com.fitset.global.exception.FitsetClientErrorException;
import com.fitset.global.exception.code.ClientErrorCode;
import java.time.Instant;
import java.util.UUID;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Slice;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

public interface NotificationRepository extends JpaRepository<Notification, UUID> {

    Slice<Notification> findAllByRecipientIdOrderByCreatedAtDescIdDesc(UUID recipientId, Pageable pageable);

    default Notification getById(UUID id) {
        return findById(id).orElseThrow(() -> new FitsetClientErrorException(ClientErrorCode.NOTIFICATION_NOT_FOUND));
    }

    long countByRecipientIdAndReadAtIsNull(UUID recipientId);

    @Modifying
    @Query("update Notification n set n.readAt = :readAt where n.recipientId = :recipientId and n.readAt is null")
    void readAllByRecipientId(@Param("recipientId") UUID recipientId, @Param("readAt") Instant readAt);

    void deleteAllByFeedId(UUID feedId);

    void deleteAllByCommentId(UUID commentId);

    @Modifying
    @Query(
            """
            delete from Notification n
            where n.recipientId = :userId
               or n.actorId = :userId
               or n.feedId in (select f.id from Feed f where f.userId = :userId)""")
    void deleteAllInvolvingUser(@Param("userId") UUID userId);
}
