package com.fitset.common;

import java.lang.annotation.Documented;
import java.lang.annotation.ElementType;
import java.lang.annotation.Retention;
import java.lang.annotation.RetentionPolicy;
import java.lang.annotation.Target;

/**
 * 데이터 접근 계층. DB·외부 공급자·토큰 기술 등 자원에 닿는 자리다.
 * 빈 등록은 스프링 데이터나 구현 모듈이 각자 하므로 여기서는 계층 표시만 한다.
 */
@Target(ElementType.TYPE)
@Retention(RetentionPolicy.RUNTIME)
@Documented
public @interface DataAccess {
}
