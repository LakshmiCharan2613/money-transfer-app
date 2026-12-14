package com.moneytransfer.architecture;

import com.tngtech.archunit.core.domain.JavaClasses;
import com.tngtech.archunit.core.importer.ClassFileImporter;
import com.tngtech.archunit.core.importer.ImportOption;
import org.junit.jupiter.api.Test;

import static com.tngtech.archunit.lang.syntax.ArchRuleDefinition.classes;
import static com.tngtech.archunit.lang.syntax.ArchRuleDefinition.noClasses;

/**
 * Fitness checks for the layering inside each module (ArchUnit).
 * Dependencies point inwards: adapter -> application -> domain. The domain is plain Java.
 */
class HexagonalArchitectureTest {

    private static final JavaClasses CLASSES = new ClassFileImporter()
            .withImportOption(ImportOption.Predefined.DO_NOT_INCLUDE_TESTS)
            .importPackages("com.moneytransfer");

    @Test
    void domainIsFrameworkFree() {
        noClasses().that().resideInAPackage("..domain..")
                .should().dependOnClassesThat().resideInAnyPackage(
                        "org.springframework..", "jakarta..", "org.hibernate..", "com.fasterxml..")
                .because("business logic must not depend on frameworks")
                .check(CLASSES);
    }

    @Test
    void sharedKernelMoneyAndErrorsAreFrameworkFree() {
        noClasses().that().resideInAnyPackage("..shared.money..", "..shared.error..")
                .should().dependOnClassesThat().resideInAnyPackage("org.springframework..", "jakarta..")
                .check(CLASSES);
    }

    @Test
    void domainDoesNotKnowApplicationOrAdapters() {
        noClasses().that().resideInAPackage("..domain..")
                .should().dependOnClassesThat().resideInAnyPackage("..application..", "..adapter..")
                .check(CLASSES);
    }

    @Test
    void applicationDoesNotKnowAdapters() {
        noClasses().that().resideInAPackage("..application..")
                .should().dependOnClassesThat().resideInAPackage("..adapter..")
                .check(CLASSES);
    }

    @Test
    void webAdaptersOnlyTalkToPorts() {
        noClasses().that().resideInAPackage("..adapter.web..")
                .should().dependOnClassesThat().resideInAnyPackage(
                        "..adapter.persistence..", "..application..", "..adapter.exchangerate..")
                .because("controllers call the module's inbound port, never services or repositories")
                .check(CLASSES);
    }

    @Test
    void jpaStaysInPersistenceAdapters() {
        noClasses().that().resideOutsideOfPackage("..adapter.persistence..")
                .should().dependOnClassesThat().resideInAPackage("jakarta.persistence..")
                .check(CLASSES);
    }

    @Test
    void controllersAreThinAdapters() {
        classes().that().haveSimpleNameEndingWith("Controller")
                .should().resideInAPackage("..adapter.web..")
                .check(CLASSES);
    }
}
