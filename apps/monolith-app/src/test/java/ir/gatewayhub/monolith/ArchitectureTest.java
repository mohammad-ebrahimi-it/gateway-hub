package ir.gatewayhub.monolith;

import com.tngtech.archunit.core.importer.ImportOption;
import com.tngtech.archunit.junit.AnalyzeClasses;
import com.tngtech.archunit.junit.ArchTest;
import com.tngtech.archunit.lang.ArchRule;

import static com.tngtech.archunit.core.domain.JavaClass.Predicates.resideInAPackage;
import static com.tngtech.archunit.lang.syntax.ArchRuleDefinition.noClasses;
import static com.tngtech.archunit.base.DescribedPredicate.not;


@AnalyzeClasses(packages = "ir.gatewayhub", importOptions = ImportOption.DoNotIncludeTests.class)
public class ArchitectureTest {

    @ArchTest
    static final ArchRule paymentSeeOnlyConfigApi = noClasses()
            .that().resideInAPackage("ir.gatewayhub.payment..")
            .should().dependOnClassesThat(
                    resideInAPackage("ir.gatewayhub.config..")
                            .and(not(resideInAPackage("ir.gatewayhub.config.api.."))));

    @ArchTest
    static final ArchRule configDoesNotKnowPayment = noClasses()
            .that().resideInAPackage("ir.gatewayhub.config..")
            .should().dependOnClassesThat().resideInAPackage("ir.gatewayhub.payment..");

    @ArchTest
    static final ArchRule paymentDoesNotKnowAdapters = noClasses()
            .that().resideInAPackage("ir.gatewayhub.payment..")
            .should().dependOnClassesThat().resideInAPackage("ir.gatewayhub.adapter..");

    @ArchTest
    static final ArchRule apiModulesArePlainJava = noClasses()
            .that().resideInAnyPackage("ir.gatewayhub.config.api..", "ir.gatewayhub.payment.api..")
            .should().dependOnClassesThat().resideInAnyPackage("org.springframework..", "jakarta..");

    @ArchTest
    static final ArchRule businessDoesNotKnowWeb = noClasses()
            .that().resideInAPackage("ir.gatewayhub.payment.transaction..")
            .should().dependOnClassesThat().resideInAPackage("ir.gatewayhub.payment.routing.web..");
}
