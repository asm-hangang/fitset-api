package com.fitset.auth.web;

import java.lang.annotation.ElementType;
import java.lang.annotation.Retention;
import java.lang.annotation.RetentionPolicy;
import java.lang.annotation.Target;

/**
 * 인증된 사용자의 식별자(UUID)를 컨트롤러 파라미터로 주입한다. {@link JwtAuthenticationFilter}가 세운 인증 컨텍스트에서 해석된다.
 */
@Target(ElementType.PARAMETER)
@Retention(RetentionPolicy.RUNTIME)
public @interface LoginUser {
}
