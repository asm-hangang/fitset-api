package com.fitset.core.user.domain;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import com.fitset.global.exception.FitsetClientErrorException;
import com.fitset.global.exception.code.ClientErrorCode;
import java.util.UUID;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;

@DisplayName("닉네임 점유")
class NicknameOccupancyTest {
    @Nested
    @DisplayName("사용 가능 여부를 확인할 때")
    class Verify {

        @Test
        @DisplayName("비어 있거나 본인이 점유한 닉네임은 사용할 수 있다")
        void allowsFreeOrOwn() {
            UUID me = UUID.randomUUID();
            assertThat(new NicknameOccupancy(null).isAvailableTo(me)).isTrue();
            assertThat(new NicknameOccupancy(me).isAvailableTo(me)).isTrue();
        }

        @Test
        @DisplayName("다른 사람이 점유하면 조회와 등록 모두 거절한다")
        void rejectsOtherHolder() {
            UUID me = UUID.randomUUID();
            NicknameOccupancy occupancy = new NicknameOccupancy(UUID.randomUUID());
            assertThat(occupancy.isAvailableTo(me)).isFalse();
            assertThatThrownBy(() -> occupancy.verifyAvailableTo(me))
                    .isInstanceOf(FitsetClientErrorException.class)
                    .extracting("errorCode")
                    .isEqualTo(ClientErrorCode.NICKNAME_DUPLICATED);
        }
    }
}
