package com.fitset;

import static com.tngtech.archunit.core.domain.JavaClass.Predicates.resideInAPackage;
import static com.tngtech.archunit.core.domain.JavaClass.Predicates.resideInAnyPackage;
import static com.tngtech.archunit.lang.syntax.ArchRuleDefinition.classes;
import static com.tngtech.archunit.lang.syntax.ArchRuleDefinition.noClasses;
import static com.tngtech.archunit.lang.syntax.ArchRuleDefinition.noFields;

import com.tngtech.archunit.core.domain.JavaClasses;
import com.tngtech.archunit.core.importer.ClassFileImporter;
import com.tngtech.archunit.core.importer.ImportOption;
import org.junit.jupiter.api.AfterAll;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.stereotype.Component;
import org.springframework.stereotype.Service;
import org.springframework.web.bind.annotation.RestController;

@DisplayName("계층 규칙")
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
                .resideInAPackage("..repository..")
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
    @DisplayName("facade 패키지에는 이름이 Facade 로 끝나는 @Component 만 둔다")
    void facadesLiveInFacadePackage() {
        classes()
                .that()
                .resideInAPackage("..facade..")
                .and()
                .areTopLevelClasses()
                .should()
                .beAnnotatedWith(Component.class)
                .andShould()
                .haveSimpleNameEndingWith("Facade")
                .check(classes);
        classes()
                .that()
                .haveSimpleNameEndingWith("Facade")
                .and()
                .areTopLevelClasses()
                .should()
                .resideInAPackage("..facade..")
                .check(classes);
    }

    @Test
    @DisplayName("파사드는 리포지토리·컨트롤러·다른 파사드를 주입하지 않는다")
    void facadesDoNotDependOnRepositoriesControllersOrOtherFacades() {
        noClasses()
                .that()
                .resideInAPackage("..facade..")
                .should()
                .dependOnClassesThat()
                .resideInAnyPackage("..repository..", "..controller..")
                .check(classes);
        noFields()
                .that()
                .areDeclaredInClassesThat()
                .resideInAPackage("..facade..")
                .should()
                .haveRawType(resideInAPackage("..facade.."))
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
    @DisplayName("서비스는 다른 서비스나 파사드를 주입하지 않는다")
    void servicesDoNotDependOnOtherServicesOrFacades() {
        noClasses()
                .that()
                .resideInAPackage("..service..")
                .should()
                .dependOnClassesThat()
                .areAnnotatedWith(Service.class)
                .orShould()
                .dependOnClassesThat()
                .resideInAPackage("..facade..")
                .check(classes);
    }

    @Test
    @DisplayName("컨트롤러는 리포지토리를 쓰지 않고 서비스나 파사드에 위임한다")
    void controllersDoNotUseRepositories() {
        noClasses()
                .that()
                .resideInAPackage("..controller..")
                .should()
                .dependOnClassesThat()
                .resideInAPackage("..repository..")
                .check(classes);
    }

    @Test
    @DisplayName("엔티티와 값 객체는 바깥 계층(controller·facade·service·dto·listener·infra)을 모른다")
    void domainDoesNotDependOnOuterLayers() {
        noClasses()
                .that()
                .resideInAPackage("..domain..")
                .should()
                .dependOnClassesThat()
                .resideInAnyPackage(
                        "..controller..", "..facade..", "..service..", "..dto..", "..listener..", "..infra..")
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
}
