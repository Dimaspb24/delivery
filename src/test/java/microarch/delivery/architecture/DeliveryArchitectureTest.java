package microarch.delivery.architecture;

import static com.tngtech.archunit.base.DescribedPredicate.describe;
import static com.tngtech.archunit.base.DescribedPredicate.not;
import static com.tngtech.archunit.core.domain.JavaClass.Predicates.equivalentTo;
import static com.tngtech.archunit.core.domain.JavaClass.Predicates.resideInAPackage;
import static com.tngtech.archunit.core.domain.JavaClass.Predicates.resideInAnyPackage;
import static com.tngtech.archunit.lang.syntax.ArchRuleDefinition.classes;
import static com.tngtech.archunit.lang.syntax.ArchRuleDefinition.noClasses;
import static com.tngtech.archunit.library.Architectures.onionArchitecture;

import com.fasterxml.jackson.annotation.JsonIgnore;
import com.fasterxml.uuid.Generators;
import com.fasterxml.uuid.impl.TimeBasedEpochRandomGenerator;
import com.tngtech.archunit.core.domain.JavaClass;
import com.tngtech.archunit.core.domain.JavaClasses;
import com.tngtech.archunit.core.importer.ClassFileImporter;
import com.tngtech.archunit.core.importer.ImportOption;
import libs.ddd.DomainEvent;
import microarch.delivery.DeliveryApplication;
import microarch.delivery.GlobalExceptionHandler;
import microarch.delivery.adapters.out.kafka.KafkaDomainEventProducer;
import microarch.delivery.core.domain.model.order.events.OrderAssignedDomainEvent;
import microarch.delivery.core.domain.model.order.events.OrderCompletedDomainEvent;
import org.junit.jupiter.api.Test;
import org.springframework.context.ApplicationEvent;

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
    private static final String KAFKA_ADAPTER = "microarch.delivery.adapters.in.kafka..";
    private static final String KAFKA_PRODUCER = "microarch.delivery.adapters.out.kafka..";
    private static final String QUARTZ_ADAPTER = "microarch.delivery.adapters.in.quartz..";
    private static final String POSTGRES_ADAPTER = "microarch.delivery.adapters.out.postgres..";
    private static final String GRPC_ADAPTER = "microarch.delivery.adapters.out.grpc..";
    private static final String CONFIG = "microarch.delivery.config..";
    private static final String DDD = DDD_PACKAGE + "..";
    private static final String ERRORS = ERRORS_PACKAGE + "..";
    private static final String JAVA = "java..";
    private static final String LOMBOK = "lombok";
    private static final String JPA = "jakarta.persistence";

    private static final JavaClasses PRODUCTION = new ClassFileImporter()
            .withImportOption(ImportOption.Predefined.DO_NOT_INCLUDE_TESTS)
            .importPackages(DELIVERY_PACKAGE, DDD_PACKAGE, ERRORS_PACKAGE);

    @Test
    void dependenciesFollowOnionArchitecture() {
        var applicationProperties = describe(
                "application properties", (JavaClass type) -> type.getName().equals("microarch.delivery.ApplicationProperties")
                        || type.getName().startsWith("microarch.delivery.ApplicationProperties$"));
        var bootstrap = resideInAPackage(CONFIG).or(equivalentTo(DeliveryApplication.class));
        var compositionRoot = bootstrap.or(applicationProperties);
        var exceptionHandler = equivalentTo(GlobalExceptionHandler.class);
        var adapters = resideInAPackage(ADAPTERS).or(exceptionHandler);

        onionArchitecture()
                .domainModels(DOMAIN_MODELS)
                .domainServices(DOMAIN_SERVICES)
                .applicationServices(APPLICATION, PORTS)
                .adapter("HTTP", resideInAPackage(HTTP_ADAPTER).or(exceptionHandler))
                .adapter("Kafka consumer", KAFKA_ADAPTER)
                .adapter("Kafka producer", KAFKA_PRODUCER)
                .adapter("Quartz", QUARTZ_ADAPTER)
                .adapter("PostgreSQL", POSTGRES_ADAPTER)
                .adapter("Geo gRPC", GRPC_ADAPTER)
                .ignoreDependency(compositionRoot, describe("any class", type -> true))
                .ensureAllClassesAreContainedInArchitectureIgnoring(
                        compositionRoot.or(resideInAPackage(DDD)).or(resideInAPackage(ERRORS)))
                .check(PRODUCTION);

        var domainEventProducer = equivalentTo(KafkaDomainEventProducer.class);
        noClasses().that(resideInAnyPackage(HTTP_ADAPTER, KAFKA_ADAPTER, KAFKA_PRODUCER, QUARTZ_ADAPTER)
                .or(exceptionHandler).and(not(domainEventProducer)))
                .should().dependOnClassesThat().resideInAPackage(DOMAIN)
                .check(PRODUCTION);

        var orderEvents = equivalentTo(OrderAssignedDomainEvent.class).or(equivalentTo(OrderCompletedDomainEvent.class));
        noClasses().that(domainEventProducer)
                .should().dependOnClassesThat(resideInAPackage(DOMAIN).and(not(orderEvents)))
                .check(PRODUCTION);

        var grpcAdapter = resideInAPackage(GRPC_ADAPTER);
        noClasses().that(resideInAnyPackage(DOMAIN, APPLICATION, PORTS).or(adapters.and(not(grpcAdapter))))
                .should().dependOnClassesThat(compositionRoot)
                .check(PRODUCTION);

        noClasses().that(grpcAdapter)
                .should().dependOnClassesThat(bootstrap)
                .check(PRODUCTION);
    }

    @Test
    void domainAndSharedTypesOnlyUseApprovedDependencies() {
        var domainAndSharedTypes = resideInAnyPackage(DOMAIN, DDD, ERRORS);
        var approvedDependencies = resideInAnyPackage(DOMAIN, DDD, ERRORS, JAVA, LOMBOK, JPA);
        var domainEvent = equivalentTo(DomainEvent.class);

        classes().that(domainAndSharedTypes.and(not(domainEvent)))
                .should().onlyDependOnClassesThat(approvedDependencies)
                .check(PRODUCTION);

        classes().that(domainEvent)
                .should().onlyDependOnClassesThat(
                        approvedDependencies.or(equivalentTo(ApplicationEvent.class)).or(equivalentTo(JsonIgnore.class))
                                .or(equivalentTo(Generators.class)).or(equivalentTo(TimeBasedEpochRandomGenerator.class)))
                .check(PRODUCTION);
    }
}
