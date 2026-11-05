package com.fitset.domain.user.profile;

import com.fitset.global.error.ClientErrorCode;
import com.fitset.global.error.FitsetClientErrorException;
import jakarta.persistence.Column;
import jakarta.persistence.Embeddable;
import java.util.List;
import java.util.Locale;
import lombok.AccessLevel;
import lombok.EqualsAndHashCode;
import lombok.Getter;
import lombok.NoArgsConstructor;

@Embeddable
@Getter
@EqualsAndHashCode
@NoArgsConstructor(access = AccessLevel.PROTECTED)
public class Nickname {

    private static final List<String> RESERVED_WORDS = List.of(
            "fitset", "핏셋", "피트셋",
            "admin", "관리자", "운영자", "운영팀",
            "official", "공식",
            "moderator", "고객센터",
            "test", "테스트");

    @Column(name = "nickname", nullable = false)
    private String value;

    public Nickname(String value) {
        verifyNotReserved(value);
        this.value = value;
    }

    private static void verifyNotReserved(String value) {
        if (RESERVED_WORDS.stream().anyMatch(value.toLowerCase(Locale.ROOT)::contains)) {
            throw new FitsetClientErrorException(ClientErrorCode.NICKNAME_NOT_ALLOWED);
        }
    }
}
