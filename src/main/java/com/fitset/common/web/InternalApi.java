package com.fitset.common.web;

import java.lang.annotation.Documented;
import java.lang.annotation.ElementType;
import java.lang.annotation.Retention;
import java.lang.annotation.RetentionPolicy;
import java.lang.annotation.Target;

/**
 * AI 서버 전용 서버간 API 컨트롤러 표시. 앱 API 와 달리 {@code /api/v{version}} 프리픽스를 붙이지 않는다.
 *
 * <p>컨트롤러가 도메인 패키지에 흩어져 있어 패키지 이름으로는 구분할 수 없으므로 표시를 애너테이션으로 둔다.
 */
@Documented
@Target(ElementType.TYPE)
@Retention(RetentionPolicy.RUNTIME)
public @interface InternalApi {}
