package com.fitset.core.domain.notification.repository;

import com.fitset.core.domain.common.exception.custom.FitsetClientErrorException;
import com.fitset.core.domain.common.exception.errorcode.ClientErrorCode;
import com.fitset.core.domain.notification.Notification;
import java.time.Instant;
import java.util.Optional;
import java.util.UUID;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Slice;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.Repository;
import org.springframework.data.repository.query.Param;

public interface NotificationRepository extends Repository<Notification, UUID> {

    Slice<Notification> findAllByRecipientIdOrderByCreatedAtDescIdDesc(UUID recipientId, Pageable pageable);

    Optional<Notification> findById(UUID id);

    default Notification getById(UUID id) {
        return findById(id)
                .orElseThrow(() -> new FitsetClientErrorException(ClientErrorCode.NOTIFICATION_NOT_FOUND));
    }

    long countByRecipientIdAndReadAtIsNull(UUID recipientId);

    Notification save(Notification notification);

    @Modifying
    @Query("update Notification n set n.readAt = :readAt where n.recipientId = :recipientId and n.readAt is null")
    void readAllByRecipientId(@Param("recipientId") UUID recipientId, @Param("readAt") Instant readAt);

    void deleteAllByFeedId(UUID feedId);

    void deleteAllByCommentId(UUID commentId);

    @Modifying
    @Query("""
            delete from Notification n
            where n.recipientId = :userId
               or n.actorId = :userId
               or n.feedId in (select f.id from Feed f where f.userId = :userId)""")
    void deleteAllInvolvingUser(@Param("userId") UUID userId);
}
