package com.example.spamer.user;

import static com.tngtech.archunit.lang.syntax.ArchRuleDefinition.noClasses;
import static com.tngtech.archunit.library.Architectures.layeredArchitecture;

import com.tngtech.archunit.core.domain.JavaClasses;
import com.tngtech.archunit.core.importer.ClassFileImporter;
import com.tngtech.archunit.core.importer.ImportOption;
import org.junit.jupiter.api.Test;

/**
 * Правила Clean Architecture, проверяемые на скомпилированных классах сервиса.
 *
 * <ul>
 *   <li>зависимости направлены внутрь: {@code config} → {@code adapter} → {@code application}
 *       → {@code domain};</li>
 *   <li>домен — чистая Java: без Spring, JPA, Kafka, Jackson и Bean Validation;</li>
 *   <li>сценарии (application) не знают о фреймворках и внешних системах — только о портах;
 *       Reactor разрешён: сервис реактивный, и Mono/Flux — часть контрактов портов;</li>
 *   <li>входные адаптеры (web, Kafka-консьюмеры) не обращаются к выходным (БД, Kafka, HTTP)
 *       напрямую, а только через сценарии.</li>
 * </ul>
 */
class ArchitectureTest {

    static final String BASE = "com.example.spamer.user";

    static final JavaClasses CLASSES = new ClassFileImporter()
            .withImportOption(ImportOption.Predefined.DO_NOT_INCLUDE_TESTS)
            .importPackages(BASE);

    @Test
    void dependenciesPointInward() {
        layeredArchitecture().consideringOnlyDependenciesInLayers()
                .layer("Domain").definedBy(BASE + ".domain..")
                .layer("Application").definedBy(BASE + ".application..")
                .layer("Adapters").definedBy(BASE + ".adapter..")
                .layer("Config").definedBy(BASE + ".config..")
                .whereLayer("Config").mayNotBeAccessedByAnyLayer()
                .whereLayer("Adapters").mayOnlyBeAccessedByLayers("Config")
                .whereLayer("Application").mayOnlyBeAccessedByLayers("Adapters", "Config")
                .whereLayer("Domain").mayOnlyBeAccessedByLayers("Application", "Adapters", "Config")
                .check(CLASSES);
    }

    @Test
    void domainIsPlainJava() {
        noClasses().that().resideInAPackage(BASE + ".domain..")
                .should().dependOnClassesThat().resideInAnyPackage(
                        "org.springframework..", "jakarta.persistence..", "jakarta.validation..",
                        "org.apache.kafka..", "com.fasterxml.jackson..", "reactor..", "lombok..")
                .check(CLASSES);
    }

    @Test
    void useCasesDoNotKnowFrameworks() {
        noClasses().that().resideInAPackage(BASE + ".application..")
                .should().dependOnClassesThat().resideInAnyPackage(
                        "org.springframework..", "jakarta.persistence..", "jakarta.servlet..",
                        "org.apache.kafka..", "feign..", "io.minio..", "com.fasterxml.jackson..")
                .check(CLASSES);
    }

    @Test
    void inboundAdaptersGoThroughUseCases() {
        noClasses().that().resideInAPackage(BASE + ".adapter.in..")
                .should().dependOnClassesThat().resideInAPackage(BASE + ".adapter.out..")
                .check(CLASSES);
    }

    @Test
    void outboundAdaptersDoNotCallInboundOnes() {
        noClasses().that().resideInAPackage(BASE + ".adapter.out..")
                .should().dependOnClassesThat().resideInAPackage(BASE + ".adapter.in..")
                .check(CLASSES);
    }
}
