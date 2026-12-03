package br.com.reservaai.core;

import org.junit.jupiter.api.Test;
import org.springframework.modulith.core.ApplicationModules;
import org.springframework.modulith.docs.Documenter;

class ModularityTest {

    ApplicationModules modules = ApplicationModules.of(CoreApplication.class);

    @Test
    void checkModuleBorders() {
        modules.verify();
    }

    @Test
    void generateDocumentation() {
        new Documenter(modules).writeDocumentation();
    }
}
