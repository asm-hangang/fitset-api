package com.fitset.core.user.service;

import com.fitset.core.user.domain.Nickname;
import com.fitset.core.user.domain.NicknameOccupancy;
import com.fitset.core.user.store.RedisNicknameReservationStore;
import java.util.UUID;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;

@Service
@RequiredArgsConstructor
public class NicknameReservationService {

    private final RedisNicknameReservationStore redisNicknameReservationStore;

    public NicknameOccupancy reservationOf(Nickname nickname) {
        return redisNicknameReservationStore.findReservation(nickname);
    }

    public boolean tryReserve(Nickname nickname, UUID userId) {
        return redisNicknameReservationStore.tryReserve(nickname, userId);
    }

    public void release(Nickname nickname, UUID userId) {
        redisNicknameReservationStore.release(nickname, userId);
    }

    public void verifyNotReservedByOther(Nickname nickname, UUID userId) {
        reservationOf(nickname).verifyAvailableTo(userId);
    }
}
