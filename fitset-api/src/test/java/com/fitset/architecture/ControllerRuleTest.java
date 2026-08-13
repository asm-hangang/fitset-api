package com.fitset.architecture;

import static com.tngtech.archunit.lang.syntax.ArchRuleDefinition.noClasses;

import com.tngtech.archunit.core.domain.JavaClasses;
import com.tngtech.archunit.core.importer.ClassFileImporter;
import com.tngtech.archunit.core.importer.ImportOption;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

class ControllerRuleTest {

    private static JavaClasses 실행_모듈_클래스들;

    @BeforeAll
    static void importClasses() {
        실행_모듈_클래스들 = new ClassFileImporter()
                .withImportOption(ImportOption.Predefined.DO_NOT_INCLUDE_TESTS)
                .importPackages("com.fitset");
    }

    @Test
    @DisplayName("컨트롤러는 계층을 건너뛰어 참조하지 않는다")
    void 컨트롤러는_리포지토리와_구현_계층을_참조하지_않는다() {
        noClasses().that().haveSimpleNameEndingWith("Controller")
                .should().dependOnClassesThat().haveSimpleNameEndingWith("Repository")
                .orShould().dependOnClassesThat().haveSimpleNameEndingWith("Reader")
                .orShould().dependOnClassesThat().haveSimpleNameEndingWith("Writer")
                .because("컨트롤러는 Service 만 호출한다")
                .check(실행_모듈_클래스들);
    }
}
