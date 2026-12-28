package com.edgareldy.springsecuritytutorial.architecture;

import static com.tngtech.archunit.lang.syntax.ArchRuleDefinition.noClasses;

import com.tngtech.archunit.core.importer.ImportOption;
import com.tngtech.archunit.junit.AnalyzeClasses;
import com.tngtech.archunit.junit.ArchTest;
import com.tngtech.archunit.lang.ArchRule;

/**
 * ArchUnit rules that keep the layers from reaching into each other.
 * <p>
 * Created by edgar.muhamyangabo on 12/28/26
 * Author : edgar.muhamyangabo
 * Date : 12/28/26
 * Project : spring-security-tutorial
 */
@AnalyzeClasses(packages = "com.edgareldy.springsecuritytutorial",
        importOptions = ImportOption.DoNotIncludeTests.class)
class ArchitectureTest {

    @ArchTest
    static final ArchRule _01_ShouldNotAccessRepositories_WhenClassIsAController =
            noClasses()
                    .that().resideInAPackage("..controller..")
                    .should().dependOnClassesThat().resideInAPackage("..repository..")
                    .because("controllers delegate data access to the service layer")
                    .allowEmptyShould(true);

    @ArchTest
    static final ArchRule _02_ShouldNotDependOnControllers_WhenClassIsAService =
            noClasses()
                    .that().resideInAPackage("..service..")
                    .should().dependOnClassesThat().resideInAPackage("..controller..")
                    .because("the service layer ignores the web layer")
                    .allowEmptyShould(true);

    @ArchTest
    static final ArchRule _03_ShouldNotDependOnServices_WhenClassIsARepository =
            noClasses()
                    .that().resideInAPackage("..repository..")
                    .should().dependOnClassesThat().resideInAPackage("..service..")
                    .because("the repository layer is the lowest one")
                    .allowEmptyShould(true);
}
