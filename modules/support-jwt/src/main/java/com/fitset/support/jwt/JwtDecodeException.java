package com.fitset.support.jwt;

/**
 * 토큰을 해석할 수 없을 때 던진다. 상위 모듈이 자신의 예외 체계로 변환해 쓴다.
 */
public class JwtDecodeException extends RuntimeException {

    public JwtDecodeException(Throwable cause) {
        super(cause);
    }
}
