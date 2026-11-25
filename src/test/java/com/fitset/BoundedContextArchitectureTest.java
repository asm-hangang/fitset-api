package com.fitset;

import static com.tngtech.archunit.lang.syntax.ArchRuleDefinition.noClasses;
import static com.tngtech.archunit.library.dependencies.SlicesRuleDefinition.slices;

import com.tngtech.archunit.core.domain.JavaClasses;
import com.tngtech.archunit.core.importer.ClassFileImporter;
import com.tngtech.archunit.core.importer.ImportOption;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

@DisplayName("바운디드 컨텍스트 의존 규칙")
class BoundedContextArchitectureTest {

    private static final JavaClasses CLASSES = new ClassFileImporter()
            .withImportOption(new ImportOption.DoNotIncludeTests())
            .importPackages("com.fitset");

    private void verifyNoDependency(String context, String... forbidden) {
        noClasses().that().resideInAPackage("com.fitset.domain." + context + "..")
                .should().dependOnClassesThat().resideInAnyPackage(forbidden)
                .check(CLASSES);
    }

    @Test
    @DisplayName("컨텍스트 사이에 순환 의존이 없다")
    void contextsAreFreeOfCycles() {
        slices().matching("com.fitset.domain.(*)..").should().beFreeOfCycles().check(CLASSES);
    }

    @Test
    @DisplayName("카탈로그는 다른 컨텍스트를 모른다")
    void exerciseDependsOnNoContext() {
        verifyNoDependency("exercise",
                "com.fitset.domain.training..", "com.fitset.domain.social..", "com.fitset.domain.user..",
                "com.fitset.domain.notification..", "com.fitset.domain.auth..", "com.fitset.domain.ranking..",
                "com.fitset.domain.report..");
    }

    @Test
    @DisplayName("프로필은 카탈로그 말고 다른 컨텍스트를 모른다")
    void userDependsOnlyOnExercise() {
        verifyNoDependency("user",
                "com.fitset.domain.training..", "com.fitset.domain.social..", "com.fitset.domain.notification..",
                "com.fitset.domain.auth..", "com.fitset.domain.ranking..", "com.fitset.domain.report..");
    }

    @Test
    @DisplayName("트레이닝은 소셜과 그 아래 컨텍스트를 모른다")
    void trainingDoesNotKnowSocial() {
        verifyNoDependency("training",
                "com.fitset.domain.social..", "com.fitset.domain.notification..", "com.fitset.domain.auth..",
                "com.fitset.domain.ranking..", "com.fitset.domain.report..");
    }

    @Test
    @DisplayName("소셜은 알림을 모른다")
    void socialDoesNotKnowNotification() {
        verifyNoDependency("social",
                "com.fitset.domain.notification..", "com.fitset.domain.auth..", "com.fitset.domain.ranking..",
                "com.fitset.domain.report..");
    }

    @Test
    @DisplayName("계정은 소셜·트레이닝·알림을 모른다")
    void authDoesNotKnowDownstream() {
        verifyNoDependency("auth",
                "com.fitset.domain.training..", "com.fitset.domain.social..", "com.fitset.domain.notification..",
                "com.fitset.domain.ranking..", "com.fitset.domain.report..");
    }

    @Test
    @DisplayName("알림과 신고는 트레이닝·카탈로그를 직접 읽지 않는다")
    void notificationAndReportReadFeedSummaryOnly() {
        verifyNoDependency("notification", "com.fitset.domain.training..", "com.fitset.domain.exercise..");
        verifyNoDependency("report", "com.fitset.domain.training..", "com.fitset.domain.exercise..");
    }

    @Test
    @DisplayName("이벤트 리스너는 리포지토리를 직접 쓰지 않고 서비스에 위임한다")
    void listenersDelegateToServices() {
        noClasses().that().resideInAPackage("com.fitset.listener..")
                .should().dependOnClassesThat().haveSimpleNameEndingWith("Repository")
                .check(CLASSES);
    }
}
