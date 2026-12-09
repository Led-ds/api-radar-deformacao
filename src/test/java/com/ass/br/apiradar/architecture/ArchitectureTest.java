package com.ass.br.apiradar.architecture;

import com.tngtech.archunit.core.domain.JavaClasses;
import com.tngtech.archunit.core.importer.ClassFileImporter;
import com.tngtech.archunit.core.importer.ImportOption;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import static com.tngtech.archunit.lang.syntax.ArchRuleDefinition.classes;
import static com.tngtech.archunit.lang.syntax.ArchRuleDefinition.noClasses;
import static com.tngtech.archunit.lang.syntax.ArchRuleDefinition.noFields;
import static com.tngtech.archunit.lang.syntax.ArchRuleDefinition.noMethods;
import static com.tngtech.archunit.library.dependencies.SlicesRuleDefinition.slices;

/**
 * Testes arquiteturais automatizados com ArchUnit para garantir conformidade
 * com Clean Architecture, Monólito Modular e prevenção de acoplamento circular.
 */
public class ArchitectureTest {

    private static JavaClasses importedClasses;

    @BeforeAll
    static void setup() {
        importedClasses = new ClassFileImporter()
                .withImportOption(ImportOption.Predefined.DO_NOT_INCLUDE_TESTS)
                .importPackages("com.ass.br.apiradar");
    }

    @Test
    @DisplayName("Garante ausência absoluta de dependências circulares entre os módulos implementados (shared, territory, catalog, interferometry, evidence)")
    void noCircularDependenciesBetweenImplementedModules() {
        JavaClasses modularClasses = new ClassFileImporter()
                .withImportOption(ImportOption.Predefined.DO_NOT_INCLUDE_TESTS)
                .importPackages(
                        "com.ass.br.apiradar.shared",
                        "com.ass.br.apiradar.territory",
                        "com.ass.br.apiradar.catalog",
                        "com.ass.br.apiradar.interferometry",
                        "com.ass.br.apiradar.evidence"
                );

        slices().matching("com.ass.br.apiradar.(*)..")
                .should().beFreeOfCycles()
                .check(modularClasses);
    }

    @Test
    @DisplayName("O módulo shared não pode depender dos módulos territory, catalog, interferometry ou evidence")
    void sharedModuleDoesNotDependOnOtherModules() {
        noClasses().that().resideInAPackage("com.ass.br.apiradar.shared..")
                .should().dependOnClassesThat().resideInAnyPackage(
                        "com.ass.br.apiradar.territory..",
                        "com.ass.br.apiradar.catalog..",
                        "com.ass.br.apiradar.interferometry..",
                        "com.ass.br.apiradar.evidence.."
                )
                .check(importedClasses);
    }

    @Test
    @DisplayName("O módulo territory não pode depender dos módulos catalog, interferometry ou evidence")
    void territoryDoesNotDependOnCatalogOrInterferometry() {
        noClasses().that().resideInAPackage("com.ass.br.apiradar.territory..")
                .should().dependOnClassesThat().resideInAnyPackage(
                        "com.ass.br.apiradar.catalog..",
                        "com.ass.br.apiradar.interferometry..",
                        "com.ass.br.apiradar.evidence.."
                )
                .check(importedClasses);
    }

    @Test
    @DisplayName("O módulo catalog não pode depender do módulo interferometry")
    void catalogDoesNotDependOnInterferometry() {
        noClasses().that().resideInAPackage("com.ass.br.apiradar.catalog..")
                .should().dependOnClassesThat().resideInAPackage("com.ass.br.apiradar.interferometry..")
                .check(importedClasses);
    }

    @Test
    @DisplayName("A camada de domínio pura do territory não deve depender de classes do Spring ou Web")
    void territoryDomainDoesNotDependOnSpringOrWeb() {
        noClasses().that().resideInAPackage("com.ass.br.apiradar.territory.domain..")
                .should().dependOnClassesThat().resideInAnyPackage(
                        "org.springframework.web..",
                        "org.springframework.stereotype..",
                        "jakarta.servlet.."
                )
                .check(importedClasses);
    }

    @Test
    @DisplayName("A camada de domínio pura do interferometry não deve depender de classes do Spring ou Web")
    void interferometryDomainDoesNotDependOnSpringOrWeb() {
        noClasses().that().resideInAPackage("com.ass.br.apiradar.interferometry.domain..")
                .should().dependOnClassesThat().resideInAnyPackage(
                        "org.springframework.web..",
                        "org.springframework.stereotype..",
                        "jakarta.servlet.."
                )
                .check(importedClasses);
    }

    @Test
    @DisplayName("Módulos científicos ativos (shared, territory, catalog, interferometry, evidence) não podem depender de pacotes legados")
    void activeModulesMustNotDependOnLegacyPackages() {
        noClasses().that().resideInAnyPackage(
                        "com.ass.br.apiradar.shared..",
                        "com.ass.br.apiradar.territory..",
                        "com.ass.br.apiradar.catalog..",
                        "com.ass.br.apiradar.interferometry..",
                        "com.ass.br.apiradar.evidence.."
                )
                .should().dependOnClassesThat().resideInAnyPackage(
                        "com.ass.br.apiradar.domain..",
                        "com.ass.br.apiradar.presentation..",
                        "com.ass.br.apiradar.infrastructure..",
                        "com.ass.br.apiradar.application.."
                )
                .check(importedClasses);
    }

    @Test
    @DisplayName("A camada de domínio pura do evidence não deve depender de Spring, JPA, Hibernate ou Servlet")
    void evidenceDomainDoesNotDependOnSpringOrJpaOrWeb() {
        noClasses().that().resideInAPackage("com.ass.br.apiradar.evidence.domain..")
                .should().dependOnClassesThat().resideInAnyPackage(
                        "org.springframework..",
                        "jakarta.persistence..",
                        "org.hibernate..",
                        "jakarta.servlet.."
                )
                .check(importedClasses);
    }

    @Test
    @DisplayName("O módulo evidence não pode introduzir semântica de risco automático, deslocamento vertical, CNN, alertas ou Haversine")
    void evidenceModuleMustNotContainRiskOrVerticalSemantics() {
        String forbiddenPattern = "(?i).*(risk|risco|vertical|cnn|alert|haversine).*";

        noClasses().that().resideInAPackage("com.ass.br.apiradar.evidence..")
                .should().haveNameMatching(forbiddenPattern)
                .check(importedClasses);

        noFields().that().areDeclaredInClassesThat().resideInAPackage("com.ass.br.apiradar.evidence..")
                .should().haveNameMatching(forbiddenPattern)
                .check(importedClasses);

        noMethods().that().areDeclaredInClassesThat().resideInAPackage("com.ass.br.apiradar.evidence..")
                .should().haveNameMatching(forbiddenPattern)
                .check(importedClasses);
    }

    @Test
    @DisplayName("Nenhum componente do backend pode reintroduzir cálculo de deslocamento via Haversine")
    void noHaversineDisplacementCalculationAllowed() {
        noClasses().that().resideInAPackage("com.ass.br.apiradar..")
                .should().haveSimpleNameContaining("CalculoGeoespacial")
                .check(importedClasses);

        noMethods().that().areDeclaredInClassesThat().resideInAPackage("com.ass.br.apiradar..")
                .should().haveNameMatching("(?i).*haversine.*")
                .check(importedClasses);
    }

    @Test
    @DisplayName("Todo bean Spring legado (Controller, Service, Component, Configuration) deve estar isolado via @ConditionalOnProperty")
    void legacySpringBeansMustBeConditionallyIsolated() {
        JavaClasses legacyClasses = new ClassFileImporter()
                .withImportOption(ImportOption.Predefined.DO_NOT_INCLUDE_TESTS)
                .importPackages(
                        "com.ass.br.apiradar.domain",
                        "com.ass.br.apiradar.presentation",
                        "com.ass.br.apiradar.infrastructure",
                        "com.ass.br.apiradar.application"
                );

        classes().that().areAnnotatedWith(org.springframework.web.bind.annotation.RestController.class)
                .or().areAnnotatedWith(org.springframework.stereotype.Service.class)
                .or().areAnnotatedWith(org.springframework.stereotype.Component.class)
                .or().areAnnotatedWith(org.springframework.context.annotation.Configuration.class)
                .should().beAnnotatedWith(org.springframework.boot.autoconfigure.condition.ConditionalOnProperty.class)
                .check(legacyClasses);
    }
}
