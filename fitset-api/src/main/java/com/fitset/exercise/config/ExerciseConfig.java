package com.fitset.exercise.config;

import com.fitset.exercise.MediaUrlFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

@Configuration
public class ExerciseConfig {

    // core 는 스프링을 모르므로 설정 주입과 빈 등록은 실행 모듈이 맡는다.
    @Bean
    public MediaUrlFactory mediaUrlFactory(@Value("${fitset.media.base-url}") String baseUrl) {
        return new MediaUrlFactory(baseUrl);
    }
}
