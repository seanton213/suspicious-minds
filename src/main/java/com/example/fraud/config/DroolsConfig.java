package com.example.fraud.config;

import org.kie.api.KieServices;
import org.kie.api.builder.KieBuilder;
import org.kie.api.builder.KieFileSystem;
import org.kie.api.builder.Message;
import org.kie.api.runtime.KieContainer;
import org.kie.internal.io.ResourceFactory;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

/**
 * Programmatic Drools 8 configuration.
 *
 * kie-spring was removed in Drools 8 — we wire the KieContainer directly as a
 * Spring bean. Rules are loaded from src/main/resources/rules/*.drl at startup
 * and compiled once; the container is then shared across all evaluations.
 */
@Configuration
public class DroolsConfig {

    @Bean
    public KieContainer kieContainer() {
        KieServices ks = KieServices.Factory.get();
        KieFileSystem kfs = ks.newKieFileSystem();

        kfs.write(ResourceFactory.newClassPathResource("rules/fraud-detection.drl"));
        kfs.write(ResourceFactory.newClassPathResource("rules/velocity-rules.drl"));

        KieBuilder kb = ks.newKieBuilder(kfs).buildAll();

        if (kb.getResults().hasMessages(Message.Level.ERROR)) {
            throw new IllegalStateException(
                    "Drools rule compilation failed:\n" + kb.getResults()
            );
        }

        return ks.newKieContainer(kb.getKieModule().getReleaseId());
    }
}
