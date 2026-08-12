package com.fitset.client.oauth;

/**
 * 공급자 토큰이 유효하지 않거나 공급자와 통신하지 못했을 때 던진다.
 * 상위 모듈이 자신의 예외 체계로 변환해 쓴다.
 */
public class OAuthClientException extends RuntimeException {

    public OAuthClientException(String message) {
        super(message);
    }

    public OAuthClientException(String message, Throwable cause) {
        super(message, cause);
    }
}
