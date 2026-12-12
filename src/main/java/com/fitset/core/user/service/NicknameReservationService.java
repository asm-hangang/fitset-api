package com.fitset.core.user.service;

import com.fitset.core.user.domain.Nickname;
import com.fitset.core.user.repository.NicknameReservationRedisRepository;
import com.fitset.global.exception.FitsetClientErrorException;
import com.fitset.global.exception.code.ClientErrorCode;
import java.util.UUID;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;

@Service
@RequiredArgsConstructor
public class NicknameReservationService {

    private final NicknameReservationRedisRepository nicknameReservationRedisRepository;

    public boolean isReservedByOther(Nickname nickname, UUID userId) {
        return nicknameReservationRedisRepository.existsByNicknameAndUserIdNot(nickname, userId);
    }

    public void reserve(Nickname nickname, UUID userId) {
        nicknameReservationRedisRepository.reserve(nickname, userId);
    }

    public void release(Nickname nickname) {
        nicknameReservationRedisRepository.release(nickname);
    }

    public void verifyNotReservedByOther(Nickname nickname, UUID userId) {
        if (nicknameReservationRedisRepository.existsByNicknameAndUserIdNot(nickname, userId)) {
            throw new FitsetClientErrorException(ClientErrorCode.NICKNAME_DUPLICATED);
        }
    }
}
