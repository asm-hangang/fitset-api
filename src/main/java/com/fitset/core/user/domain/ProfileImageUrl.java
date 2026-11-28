package com.fitset.domain.user.profile;

import com.fitset.global.error.ClientErrorCode;
import com.fitset.global.error.FitsetClientErrorException;
import jakarta.persistence.Column;
import jakarta.persistence.Embeddable;
import java.net.URI;
import java.net.URISyntaxException;
import java.util.Set;
import lombok.AccessLevel;
import lombok.EqualsAndHashCode;
import lombok.Getter;
import lombok.NoArgsConstructor;

@Embeddable
@Getter
@EqualsAndHashCode
@NoArgsConstructor(access = AccessLevel.PROTECTED)
public class ProfileImageUrl {

    private static final int MAX_LENGTH = 500;
    private static final String SCHEME = "https";
    private static final Set<String> ALLOWED_HOSTS = Set.of(
            "placehold.co",
            "k.kakaocdn.net", "img1.kakaocdn.net", "t1.kakaocdn.net");

    @Column(name = "profile_image_url", nullable = false)
    private String value;

    public ProfileImageUrl(String value) {
        verify(value);
        this.value = value;
    }

    private static void verify(String value) {
        if (value.length() > MAX_LENGTH || !isAllowed(value)) {
            throw new FitsetClientErrorException(ClientErrorCode.INVALID_REQUEST);
        }
    }

    private static boolean isAllowed(String value) {
        try {
            URI uri = new URI(value);
            return SCHEME.equals(uri.getScheme()) && uri.getHost() != null && ALLOWED_HOSTS.contains(uri.getHost());
        } catch (URISyntaxException e) {
            return false;
        }
    }
}
