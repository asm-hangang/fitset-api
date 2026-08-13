package com.fitset.common;

import java.lang.annotation.Documented;
import java.lang.annotation.ElementType;
import java.lang.annotation.Retention;
import java.lang.annotation.RetentionPolicy;
import java.lang.annotation.Target;
import org.springframework.stereotype.Component;

/**
 * 구현 계층. 상세 구현 로직을 갖고 자원 접근을 맡으며, 여러 유스케이스가 재사용한다.
 * 패키지가 개념 단위라 계층이 패키지에 드러나지 않으므로, 이 표시가 계층의 근거가 된다.
 */
@Target(ElementType.TYPE)
@Retention(RetentionPolicy.RUNTIME)
@Documented
@Component
public @interface Implement {
}
