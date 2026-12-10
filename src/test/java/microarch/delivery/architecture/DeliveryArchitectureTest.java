package microarch.delivery.architecture;

import static com.tngtech.archunit.base.DescribedPredicate.describe;
import static com.tngtech.archunit.core.domain.JavaClass.Predicates.equivalentTo;
import static com.tngtech.archunit.core.domain.JavaClass.Predicates.resideInAPackage;
import static com.tngtech.archunit.lang.syntax.ArchRuleDefinition.classes;
import static com.tngtech.archunit.lang.syntax.ArchRuleDefinition.noClasses;
import static com.tngtech.archunit.library.Architectures.onionArchitecture;
import static com.tngtech.archunit.library.freeze.FreezingArchRule.freeze;

import com.tngtech.archunit.core.domain.JavaClasses;
import com.tngtech.archunit.core.importer.ClassFileImporter;
import com.tngtech.archunit.core.importer.ImportOption;
import microarch.delivery.DefaultDomainEventPublisher;
import microarch.delivery.DeliveryApplication;
import microarch.delivery.GlobalExceptionHandler;
import org.junit.jupiter.api.Test;

class DeliveryArchitectureTest {

    private static final String DELIVERY_PACKAGE = "microarch.delivery";
    private static final String DDD_PACKAGE = "libs.ddd";
    private static final String ERRORS_PACKAGE = "libs.errs";

    private static final String DOMAIN = "microarch.delivery.core.domain..";
    private static final String DOMAIN_MODELS = "microarch.delivery.core.domain.model..";
    private static final String DOMAIN_SERVICES = "microarch.delivery.core.domain.services..";
    private static final String APPLICATION = "microarch.delivery.core.application..";
    private static final String PORTS = "microarch.delivery.core.ports..";
    private static final String ADAPTERS = "microarch.delivery.adapters..";
    private static final String HTTP_ADAPTER = "microarch.delivery.adapters.in.http..";
    private static final String QUARTZ_ADAPTER = "microarch.delivery.adapters.in.quartz..";
    private static final String POSTGRES_ADAPTER = "microarch.delivery.adapters.out.postgres..";
    private static final String CONFIG = "microarch.delivery.config..";
    private static final String DDD = DDD_PACKAGE + "..";
    private static final String ERRORS = ERRORS_PACKAGE + "..";
    private static final String JAVA = "java..";
    private static final String LOMBOK = "lombok";

    private static final JavaClasses PRODUCTION = new ClassFileImporter()
            .withImportOption(ImportOption.Predefined.DO_NOT_INCLUDE_TESTS)
            .importPackages(DELIVERY_PACKAGE, DDD_PACKAGE, ERRORS_PACKAGE);

    @Test
    void dependenciesFollowOnionArchitecture() {
        var compositionRoot = resideInAPackage(CONFIG).or(describe(
                "application properties", type -> type.getName().equals("microarch.delivery.ApplicationProperties")
                        || type.getName().startsWith("microarch.delivery.ApplicationProperties$")))
                .or(equivalentTo(DeliveryApplication.class));
        var exceptionHandler = equivalentTo(GlobalExceptionHandler.class);
        var eventPublisher = equivalentTo(DefaultDomainEventPublisher.class);
        var adapters = resideInAPackage(ADAPTERS).or(exceptionHandler).or(eventPublisher);

        onionArchitecture()
                .domainModels(DOMAIN_MODELS)
                .domainServices(DOMAIN_SERVICES)
                .applicationServices(APPLICATION, PORTS)
                .adapter("HTTP", resideInAPackage(HTTP_ADAPTER).or(exceptionHandler))
                .adapter("Quartz", QUARTZ_ADAPTER)
                .adapter("PostgreSQL", POSTGRES_ADAPTER)
                .adapter("Spring events", eventPublisher)
                .ignoreDependency(compositionRoot, describe("any class", type -> true))
                .ensureAllClassesAreContainedInArchitectureIgnoring(
                        compositionRoot.or(resideInAPackage(DDD)).or(resideInAPackage(ERRORS)))
                .check(PRODUCTION);

        freeze(noClasses().that(adapters)
                .should().dependOnClassesThat().resideInAPackage(DOMAIN)
                .as("Delivery adapters do not depend directly on the domain")).check(PRODUCTION);

        noClasses().that(resideInAPackage(DOMAIN).or(resideInAPackage(APPLICATION))
                .or(resideInAPackage(PORTS)).or(adapters))
                .should().dependOnClassesThat(compositionRoot)
                .check(PRODUCTION);
    }

    @Test
    void domainAndSharedTypesOnlyUseApprovedDependencies() {
        freeze(classes().that().resideInAnyPackage(DOMAIN, DDD, ERRORS)
                .should().onlyDependOnClassesThat().resideInAnyPackage(DOMAIN, DDD, ERRORS, JAVA, LOMBOK)
                .as("Domain and shared types only depend on domain types, shared types, and the JDK")).check(PRODUCTION);
    }
}
