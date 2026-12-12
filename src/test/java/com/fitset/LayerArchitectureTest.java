package com.fitset;

import static com.tngtech.archunit.core.domain.JavaClass.Predicates.resideInAnyPackage;
import static com.tngtech.archunit.lang.syntax.ArchRuleDefinition.classes;
import static com.tngtech.archunit.lang.syntax.ArchRuleDefinition.noClasses;
import static com.tngtech.archunit.library.dependencies.SlicesRuleDefinition.slices;

import com.tngtech.archunit.core.domain.JavaClass;
import com.tngtech.archunit.core.domain.JavaClasses;
import com.tngtech.archunit.core.importer.ClassFileImporter;
import com.tngtech.archunit.core.importer.ImportOption;
import com.tngtech.archunit.library.dependencies.SliceAssignment;
import com.tngtech.archunit.library.dependencies.SliceIdentifier;
import org.junit.jupiter.api.AfterAll;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;
import org.springframework.stereotype.Service;
import org.springframework.web.bind.annotation.RestController;

@DisplayName("계층 규칙")
@Tag("architecture")
class LayerArchitectureTest {

    private static JavaClasses allClasses;
    private static JavaClasses classes;

    @BeforeAll
    static void importClasses() {
        allClasses = new ClassFileImporter()
                .withImportOption(new ImportOption.DoNotIncludeTests())
                .importPackages("com.fitset");
        classes = allClasses.that(resideInAnyPackage("com.fitset.core..", "com.fitset.admin.."));
    }

    @Test
    @DisplayName("리포지토리는 클라이언트 오류 정책을 결정하지 않는다")
    void repositoriesDoNotChooseClientErrors() {
        noClasses()
                .that()
                .resideInAnyPackage("..repository..", "..cache..", "..store..")
                .should()
                .dependOnClassesThat()
                .haveFullyQualifiedName("com.fitset.global.exception.FitsetClientErrorException")
                .orShould()
                .dependOnClassesThat()
                .haveFullyQualifiedName("com.fitset.global.exception.code.ClientErrorCode")
                .check(classes);
    }

    @AfterAll
    static void releaseClasses() {
        allClasses = null;
        classes = null;
    }

    @Test
    @DisplayName("controller 패키지에는 이름이 Controller 로 끝나는 @RestController 만 둔다")
    void controllersLiveInControllerPackage() {
        classes()
                .that()
                .resideInAPackage("..controller..")
                .and()
                .areTopLevelClasses()
                .should()
                .beAnnotatedWith(RestController.class)
                .andShould()
                .haveSimpleNameEndingWith("Controller")
                .check(classes);
    }

    @Test
    @DisplayName("service 패키지에는 이름이 Service 로 끝나는 @Service 만 둔다")
    void servicesLiveInServicePackage() {
        classes()
                .that()
                .resideInAPackage("..service..")
                .and()
                .areTopLevelClasses()
                .should()
                .beAnnotatedWith(Service.class)
                .andShould()
                .haveSimpleNameEndingWith("Service")
                .check(classes);
        classes()
                .that()
                .areAnnotatedWith(Service.class)
                .should()
                .haveSimpleNameEndingWith("Service")
                .andShould()
                .resideInAPackage("..service..")
                .check(classes);
    }

    @Test
    @DisplayName("listener·repository·event·dto 패키지의 클래스 이름은 계층 접미어로 끝난다")
    void classNamesEndWithLayerSuffix() {
        classes()
                .that()
                .resideInAPackage("..listener..")
                .and()
                .areTopLevelClasses()
                .should()
                .haveSimpleNameEndingWith("EventListener")
                .check(classes);
        classes()
                .that()
                .resideInAPackage("..repository..")
                .and()
                .areTopLevelClasses()
                .should()
                .haveSimpleNameEndingWith("Repository")
                .check(classes);
        classes()
                .that()
                .resideInAPackage("..event..")
                .and()
                .areTopLevelClasses()
                .should()
                .haveSimpleNameEndingWith("Event")
                .check(classes);
        classes()
                .that()
                .resideInAPackage("..dto..")
                .and()
                .areTopLevelClasses()
                .should()
                .haveSimpleNameEndingWith("Request")
                .orShould()
                .haveSimpleNameEndingWith("Response")
                .check(classes);
    }

    @Test
    @DisplayName("서비스 사이에 순환 의존이 없다")
    void servicesAreFreeOfCycles() {
        slices().assignedFrom(new SliceAssignment() {
                    @Override
                    public SliceIdentifier getIdentifierOf(JavaClass type) {
                        return type.isAnnotatedWith(Service.class)
                                ? SliceIdentifier.of(type.getName())
                                : SliceIdentifier.ignore();
                    }

                    @Override
                    public String getDescription() {
                        return "각 서비스 클래스";
                    }
                })
                .should()
                .beFreeOfCycles()
                .check(classes);
    }

    @Test
    @DisplayName("컨트롤러는 리포지토리를 쓰지 않고 서비스에 위임한다")
    void controllersDoNotUseRepositories() {
        noClasses()
                .that()
                .resideInAPackage("..controller..")
                .should()
                .dependOnClassesThat()
                .resideInAnyPackage("..repository..", "..cache..", "..store..")
                .check(classes);
    }

    @Test
    @DisplayName("엔티티와 값 객체는 리포지토리와 바깥 계층을 참조하지 않는다")
    void domainDoesNotDependOnOuterLayers() {
        noClasses()
                .that()
                .resideInAPackage("..domain..")
                .should()
                .dependOnClassesThat()
                .resideInAnyPackage(
                        "..controller..",
                        "..service..",
                        "..repository..",
                        "..dto..",
                        "..listener..",
                        "..infra..",
                        "..cache..",
                        "..store..")
                .check(classes);
    }

    @Test
    @DisplayName("도메인 코드는 예외의 HTTP 변환(exception.handler)을 모른다")
    void domainsDoNotDependOnExceptionHandler() {
        noClasses()
                .should()
                .dependOnClassesThat()
                .resideInAPackage("com.fitset.global.exception.handler..")
                .check(classes);
    }

    @Test
    @DisplayName("외부 SDK 는 infra 패키지에서만 쓴다")
    void externalSdksStayInInfra() {
        noClasses()
                .that()
                .resideOutsideOfPackage("..infra..")
                .should()
                .dependOnClassesThat()
                .resideInAnyPackage(
                        "com.google.firebase..", "com.google.auth..", "software.amazon.awssdk..", "io.awspring..")
                .check(allClasses);
    }

    @Test
    @DisplayName("jjwt 는 global/security/token 과 infra 패키지에서만 쓴다")
    void jjwtStaysInSecurityTokenAndInfra() {
        noClasses()
                .that()
                .resideOutsideOfPackages("com.fitset.global.security.token..", "..infra..")
                .should()
                .dependOnClassesThat()
                .resideInAPackage("io.jsonwebtoken..")
                .check(allClasses);
    }

    @Test
    @DisplayName("Redis 클라이언트는 캐시와 저장소 구현에서만 사용한다")
    void redisBoundaries() {
        noClasses()
                .that()
                .resideOutsideOfPackages("..cache..", "..store..")
                .should()
                .dependOnClassesThat()
                .resideInAPackage("org.springframework.data.redis..")
                .check(allClasses);
        noClasses()
                .that()
                .resideInAnyPackage("..cache..", "..store..")
                .should()
                .dependOnClassesThat()
                .resideInAPackage("..service..")
                .check(classes);
        noClasses()
                .that()
                .resideInAPackage("..store..")
                .and()
                .areInterfaces()
                .should()
                .dependOnClassesThat()
                .resideInAPackage("org.springframework.data.redis..")
                .allowEmptyShould(true)
                .check(classes);
        classes()
                .that()
                .resideInAPackage("..cache..")
                .and()
                .areTopLevelClasses()
                .should()
                .haveSimpleNameEndingWith("Cache")
                .check(classes);
        classes()
                .that()
                .resideInAPackage("..store..")
                .and()
                .areTopLevelClasses()
                .should()
                .haveSimpleNameEndingWith("Store")
                .check(classes);
    }
}
