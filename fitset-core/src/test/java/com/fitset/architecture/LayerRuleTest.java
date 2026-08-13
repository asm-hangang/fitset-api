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
 * 패키지는 개념 단위라 계층이 패키지에 드러나지 않는다. 계층은 마커로 판별한다.
 * Business(@Service) → Implement(@Implement) → Data Access(@DataAccess)
 */
class LayerRuleTest {

    private static JavaClasses 코어_클래스들;

    @BeforeAll
    static void importClasses() {
        코어_클래스들 = new ClassFileImporter()
                .withImportOption(ImportOption.Predefined.DO_NOT_INCLUDE_TESTS)
                .importPackages("com.fitset");
    }

    @Test
    @DisplayName("비즈니스 계층은 데이터 접근 계층을 건너뛰어 참조하지 않는다")
    void 서비스는_자원_접근을_직접_참조하지_않는다() {
        noClasses().that().areAnnotatedWith(Service.class)
                .should().dependOnClassesThat().areAnnotatedWith(DataAccess.class)
                .because("자원 접근(DB·외부 공급자·토큰 기술)은 구현 계층이 맡는다")
                .check(코어_클래스들);
    }

    @Test
    @DisplayName("구현 계층은 비즈니스 계층을 거꾸로 참조하지 않는다")
    void 구현_계층은_서비스를_참조하지_않는다() {
        noClasses().that().areAnnotatedWith(Implement.class)
                .should().dependOnClassesThat().areAnnotatedWith(Service.class)
                .because("레이어의 참조 방향은 역류하지 않는다")
                .check(코어_클래스들);
    }

    @Test
    @DisplayName("비즈니스 계층끼리는 서로 참조하지 않는다")
    void 서비스는_다른_서비스를_참조하지_않는다() {
        noClasses().that().areAnnotatedWith(Service.class)
                .should().dependOnClassesThat().areAnnotatedWith(Service.class)
                .because("한 유스케이스를 여러 서비스로 흩지 않는다. 재사용은 구현 계층에서 한다")
                .check(코어_클래스들);
    }

    @Test
    @DisplayName("도메인·비즈니스는 웹 기술을 알지 않는다")
    void 코어는_스프링_웹을_참조하지_않는다() {
        noClasses().that().resideInAPackage("com.fitset..")
                .should().dependOnClassesThat().resideInAnyPackage(
                        "org.springframework.web..", "org.springframework.http..")
                .because("웹은 실행 모듈의 관심사다")
                .check(코어_클래스들);
    }
}
