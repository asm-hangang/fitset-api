package com.fitset;

import static com.tngtech.archunit.base.DescribedPredicate.alwaysTrue;
import static com.tngtech.archunit.core.domain.JavaClass.Predicates.resideInAPackage;
import static com.tngtech.archunit.core.domain.JavaClass.Predicates.resideInAnyPackage;
import static com.tngtech.archunit.core.domain.JavaClass.Predicates.resideOutsideOfPackage;
import static com.tngtech.archunit.lang.syntax.ArchRuleDefinition.noClasses;
import static com.tngtech.archunit.library.dependencies.SlicesRuleDefinition.slices;

import com.tngtech.archunit.core.domain.JavaClasses;
import com.tngtech.archunit.core.importer.ClassFileImporter;
import com.tngtech.archunit.core.importer.ImportOption;
import java.util.List;
import org.junit.jupiter.api.AfterAll;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.stereotype.Service;

@DisplayName("바운디드 컨텍스트 의존 규칙")
class BoundedContextArchitectureTest {

    private static JavaClasses classes;

    @BeforeAll
    static void importClasses() {
        classes = new ClassFileImporter()
                .withImportOption(new ImportOption.DoNotIncludeTests())
                .importPackages("com.fitset");
    }

    @AfterAll
    static void releaseClasses() {
        classes = null;
    }

    private static final String[] ENTRY_POINTS = {"..controller..", "..facade..", "..dto.."};

    private void verifyNoDependency(String context, String... forbidden) {
        noClasses()
                .that()
                .resideInAPackage("com.fitset.core." + context + "..")
                .and()
                .resideOutsideOfPackages(ENTRY_POINTS)
                .should()
                .dependOnClassesThat()
                .resideInAnyPackage(forbidden)
                .check(classes);
    }

    @Test
    @DisplayName("컨텍스트 사이에 순환 의존이 없다")
    void contextsAreFreeOfCycles() {
        slices().matching("com.fitset.core.(*)..")
                .should()
                .beFreeOfCycles()
                .ignoreDependency(resideInAnyPackage(ENTRY_POINTS), alwaysTrue())
                .check(classes);
    }

    @Test
    @DisplayName("카탈로그는 다른 컨텍스트를 모른다")
    void exerciseDependsOnNoContext() {
        verifyNoDependency(
                "exercise",
                "com.fitset.core.training..",
                "com.fitset.core.social..",
                "com.fitset.core.user..",
                "com.fitset.core.notification..",
                "com.fitset.core.auth..",
                "com.fitset.core.ranking..",
                "com.fitset.core.report..");
    }

    @Test
    @DisplayName("프로필은 카탈로그 말고 다른 컨텍스트를 모른다")
    void userDependsOnlyOnExercise() {
        verifyNoDependency(
                "user",
                "com.fitset.core.training..",
                "com.fitset.core.social..",
                "com.fitset.core.notification..",
                "com.fitset.core.auth..",
                "com.fitset.core.ranking..",
                "com.fitset.core.report..");
    }

    @Test
    @DisplayName("트레이닝은 소셜과 그 아래 컨텍스트를 모른다")
    void trainingDoesNotKnowSocial() {
        verifyNoDependency(
                "training",
                "com.fitset.core.social..",
                "com.fitset.core.notification..",
                "com.fitset.core.auth..",
                "com.fitset.core.ranking..",
                "com.fitset.core.report..");
    }

    @Test
    @DisplayName("소셜은 알림을 모른다")
    void socialDoesNotKnowNotification() {
        verifyNoDependency(
                "social",
                "com.fitset.core.notification..",
                "com.fitset.core.auth..",
                "com.fitset.core.ranking..",
                "com.fitset.core.report..");
    }

    @Test
    @DisplayName("계정은 소셜·트레이닝·알림을 모른다")
    void authDoesNotKnowDownstream() {
        verifyNoDependency(
                "auth",
                "com.fitset.core.training..",
                "com.fitset.core.social..",
                "com.fitset.core.notification..",
                "com.fitset.core.ranking..",
                "com.fitset.core.report..");
    }

    @Test
    @DisplayName("알림과 신고는 트레이닝·카탈로그를 직접 읽지 않는다")
    void notificationAndReportReadFeedSummaryOnly() {
        verifyNoDependency("notification", "com.fitset.core.training..", "com.fitset.core.exercise..");
        verifyNoDependency("report", "com.fitset.core.training..", "com.fitset.core.exercise..");
    }

    @Test
    @DisplayName("전환된 도메인의 서비스는 자기 도메인 리포지토리만 주입한다")
    void refactoredServicesDependOnlyOnOwnRepositories() {
        for (String context : List.of("app", "exercise", "user", "auth", "training", "social")) {
            noClasses()
                    .that()
                    .resideInAPackage("com.fitset.core." + context + ".service..")
                    .and()
                    .areAnnotatedWith(Service.class)
                    .should()
                    .dependOnClassesThat(resideInAPackage("com.fitset..repository..")
                            .and(resideOutsideOfPackage("com.fitset.core." + context + ".repository..")))
                    .check(classes);
        }
    }

    @Test
    @DisplayName("이벤트 리스너는 리포지토리를 직접 쓰지 않고 서비스에 위임한다")
    void listenersDelegateToServices() {
        noClasses()
                .that()
                .resideInAPackage("com.fitset.core..listener..")
                .should()
                .dependOnClassesThat()
                .haveSimpleNameEndingWith("Repository")
                .check(classes);
    }

    @Test
    @DisplayName("global 은 core·admin 을 모른다 — 관리자 접속기록 인터셉터만 관리자 서비스를 부른다")
    void globalDependsOnNoDomain() {
        noClasses()
                .that()
                .resideInAPackage("com.fitset.global..")
                .and()
                .doNotHaveFullyQualifiedName("com.fitset.global.security.web.AdminAccessLogInterceptor")
                .should()
                .dependOnClassesThat()
                .resideInAnyPackage("com.fitset.core..", "com.fitset.admin..")
                .check(classes);
    }
}
