package com.practice.demo;

import static com.tngtech.archunit.lang.syntax.ArchRuleDefinition.noClasses;

import com.tngtech.archunit.core.importer.ImportOption;
import com.tngtech.archunit.junit.AnalyzeClasses;
import com.tngtech.archunit.junit.ArchTest;
import com.tngtech.archunit.lang.ArchRule;

@AnalyzeClasses(packages = "com.practice.demo", importOptions = ImportOption.DoNotIncludeTests.class)
class ArchitectureTest {

    // Controller sirf service se baat kare, repository se nahi
    @ArchTest
    static final ArchRule controllersDoNotUseRepositories =
            noClasses().that().resideInAPackage("..controller..")
                    .should().dependOnClassesThat().resideInAPackage("..repository..");

    // Controller service ka interface use kare, Impl nahi
    @ArchTest
    static final ArchRule controllersDoNotUseServiceImpl =
            noClasses().that().resideInAPackage("..controller..")
                    .should().dependOnClassesThat().resideInAPackage("..serviceImpl..");

    // Order module, Product/Inventory ki repository ko seedha na chhue (sirf unki service)
    @ArchTest
    static final ArchRule orderDoesNotTouchOtherRepositories =
            noClasses().that().haveSimpleName("OrderServiceImpl")
                    .should().dependOnClassesThat().haveSimpleName("ProductRepository")
                    .orShould().dependOnClassesThat().haveSimpleName("InventoryRepository");

    // Inventory module Product ki repository na chhue
    @ArchTest
    static final ArchRule inventoryDoesNotTouchProductRepository =
            noClasses().that().haveSimpleName("InventoryServiceImpl")
                    .should().dependOnClassesThat().haveSimpleName("ProductRepository");
}