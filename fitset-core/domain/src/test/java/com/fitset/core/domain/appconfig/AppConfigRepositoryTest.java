package com.fitset.core.domain.appconfig;

import static org.assertj.core.api.Assertions.assertThat;

import com.fitset.core.domain.RepositoryTestSupport;
import com.fitset.core.domain.fixture.appconfig.AppConfigPersister;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;

class AppConfigRepositoryTest extends RepositoryTestSupport {

    @Autowired
    AppConfigRepository appConfigRepository;

    @Nested
    class 앱_설정은_처음_만든_한_행을_쓴다 {

        @Test
        void 여러_행이_있어도_처음_만든_행을_고른다() {
            AppConfigPersister.persistConfig(em, "1.0.0", "1.0.0");
            AppConfigPersister.persistConfig(em, "2.0.0", "2.0.0");

            assertThat(appConfigRepository.getCurrent().getAndroidMinVersion()).isEqualTo("1.0.0");
        }
    }
}
