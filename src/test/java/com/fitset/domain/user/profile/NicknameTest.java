package com.fitset.domain.user.profile;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import com.fitset.global.error.ClientErrorCode;
import com.fitset.global.error.FitsetClientErrorException;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;

@DisplayName("닉네임")
class NicknameTest {

    @Nested
    @DisplayName("만들 때")
    class Create {

        @ParameterizedTest(name = "\"{0}\"")
        @ValueSource(strings = {"헬창", "득근러2", "Lifter01", "열두글자닉네임열두글자닉", "StaffKim", "SupportKim"})
        @DisplayName("한글·영문·숫자 2~12자면 그대로 만든다")
        void createdWhenValid(String value) {
            assertThat(new Nickname(value).getValue()).isEqualTo(value);
        }

        @ParameterizedTest(name = "\"{0}\"")
        @ValueSource(strings = {"헬", "열세글자가넘는닉네임열세글자", "헬 창러", "Lifter_01", "득근러!", "🔥🔥", "ㅋㅋㅋ", "f1tset™"})
        @DisplayName("1자·13자 이상이거나 공백·기호·이모지·자모가 들어가면 INVALID_REQUEST 예외가 발생한다")
        void invalidWhenOutOfFormat(String value) {
            assertThatThrownBy(() -> new Nickname(value))
                    .isInstanceOf(FitsetClientErrorException.class)
                    .extracting("errorCode").isEqualTo(ClientErrorCode.INVALID_REQUEST);
        }

        @ParameterizedTest(name = "\"{0}\"")
        @ValueSource(strings = {"fitset", "FitSet공식", "admin01", "운영자", "핏셋관리자", "Official", "test01", "테스트계정"})
        @DisplayName("운영자로 보일 수 있는 단어가 들어가면 NICKNAME_NOT_ALLOWED 예외가 발생한다")
        void notAllowedWhenReservedWord(String value) {
            assertThatThrownBy(() -> new Nickname(value))
                    .isInstanceOf(FitsetClientErrorException.class)
                    .extracting("errorCode").isEqualTo(ClientErrorCode.NICKNAME_NOT_ALLOWED);
        }
    }
}
