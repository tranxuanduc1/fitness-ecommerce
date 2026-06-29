package com.duc.commerce_core_service.bootstrap;

import org.springframework.boot.CommandLineRunner;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.stereotype.Component;

@Component
@ConditionalOnProperty(prefix = "app.bootstrap.sample-data", name = "enabled", havingValue = "true", matchIfMissing = true)
public class SampleDataBootstrapRunner implements CommandLineRunner {

    private final SampleDataBootstrapService bootstrapService;

    public SampleDataBootstrapRunner(SampleDataBootstrapService bootstrapService) {
        this.bootstrapService = bootstrapService;
    }

    @Override
    public void run(String... args) {
        bootstrapService.bootstrap();
    }
}
