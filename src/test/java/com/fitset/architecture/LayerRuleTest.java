package com.fitset.architecture;

import static com.tngtech.archunit.lang.syntax.ArchRuleDefinition.noClasses;

import com.fitset.common.DataAccess;
import com.fitset.common.Implement;
import com.tngtech.archunit.core.domain.JavaClasses;
import com.tngtech.archunit.core.importer.ClassFileImporter;
import com.tngtech.archunit.core.importer.ImportOption;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.stereotype.Service;

/**
 * 패키지가 feature/layer 로 나뉘어도 계층 판별은 마커로 한다 — 이름이 아니라 마커가 계층의 근거다.
 * Business(@Service) → Implement(@Implement) → Data Access(@DataAccess)
 *
 * 아래 두 기술 격리 규칙은 모듈 경계가 컴파일 에러로 막아 주던 것을 대신한다.
 * 단일 모듈에서는 전부 한 클래스패스에 있어 컴파일러가 더 이상 막지 못한다.
 */
class LayerRuleTest {

    private static JavaClasses 전체_클래스들;

    @BeforeAll
    static void importClasses() {
        전체_클래스들 = new ClassFileImporter()
                .withImportOption(ImportOption.Predefined.DO_NOT_INCLUDE_TESTS)
                .importPackages("com.fitset");
    }

    @Test
    @DisplayName("비즈니스 계층은 데이터 접근 계층을 건너뛰어 참조하지 않는다")
    void 서비스는_자원_접근을_직접_참조하지_않는다() {
        noClasses().that().areAnnotatedWith(Service.class)
                .should().dependOnClassesThat().areAnnotatedWith(DataAccess.class)
                .because("자원 접근(DB·외부 공급자·토큰 기술)은 구현 계층이 맡는다")
                .check(전체_클래스들);
    }

    @Test
    @DisplayName("구현 계층은 비즈니스 계층을 거꾸로 참조하지 않는다")
    void 구현_계층은_서비스를_참조하지_않는다() {
        noClasses().that().areAnnotatedWith(Implement.class)
                .should().dependOnClassesThat().areAnnotatedWith(Service.class)
                .because("레이어의 참조 방향은 역류하지 않는다")
                .check(전체_클래스들);
    }

    @Test
    @DisplayName("비즈니스 계층끼리는 서로 참조하지 않는다")
    void 서비스는_다른_서비스를_참조하지_않는다() {
        noClasses().that().areAnnotatedWith(Service.class)
                .should().dependOnClassesThat().areAnnotatedWith(Service.class)
                .because("한 유스케이스를 여러 서비스로 흩지 않는다. 재사용은 구현 계층에서 한다")
                .check(전체_클래스들);
    }

    @Test
    @DisplayName("도메인·비즈니스는 웹 기술을 알지 않는다")
    void 도메인과_비즈니스는_스프링_웹을_참조하지_않는다() {
        noClasses().that().areAnnotatedWith(Service.class)
                .or().areAnnotatedWith(Implement.class)
                .or().resideInAPackage("..domain..")
                .should().dependOnClassesThat().resideInAnyPackage(
                        "org.springframework.web..", "org.springframework.http..")
                .because("웹은 controller 계층의 관심사다")
                .check(전체_클래스들);
    }

    @Test
    @DisplayName("도메인·비즈니스는 토큰 기술을 알지 않는다")
    void 도메인과_비즈니스는_jjwt_를_참조하지_않는다() {
        noClasses().that().areAnnotatedWith(Service.class)
                .or().areAnnotatedWith(Implement.class)
                .or().resideInAPackage("..domain..")
                .should().dependOnClassesThat().resideInAPackage("io.jsonwebtoken..")
                .because("jjwt 는 infra 패키지에 가둔다")
                .check(전체_클래스들);
    }
}
