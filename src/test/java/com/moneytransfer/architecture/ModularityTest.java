package com.moneytransfer.architecture;

import com.moneytransfer.MoneyTransferApplication;
import org.junit.jupiter.api.Test;
import org.springframework.modulith.core.ApplicationModules;
import org.springframework.modulith.docs.Documenter;

/**
 * Fitness check for module boundaries (Spring Modulith). Fails the build when
 *  - a module uses another module's internals (anything outside its root package, e.g. account.domain),
 *  - modules depend on each other in a cycle.
 * Allowed today: transfer -> account -> user, everyone -> shared.
 */
class ModularityTest {

    private final ApplicationModules modules = ApplicationModules.of(MoneyTransferApplication.class);

    @Test
    void moduleBoundariesAreRespected() {
        modules.verify();
    }

    @Test
    void writeModuleDocumentation() {
        // C4/PlantUML diagrams of the modules into target/spring-modulith-docs
        new Documenter(modules).writeModulesAsPlantUml().writeIndividualModulesAsPlantUml();
    }
}
