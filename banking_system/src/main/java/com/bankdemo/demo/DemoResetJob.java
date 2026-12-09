package com.bankdemo.demo;

import org.springframework.boot.CommandLineRunner;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;

@Component
@ConditionalOnProperty(name = "app.demo.enabled", havingValue = "true")
public class DemoResetJob implements CommandLineRunner {
    private final DemoDataService demo;

    public DemoResetJob(DemoDataService demo) {
        this.demo = demo;
    }

    @Override
    public void run(String... args) {
        demo.seedIfEmpty();
    }

    @Scheduled(cron = "0 0 3 * * *", zone = "UTC")
    public void nightlyReset() {
        demo.truncate();
        demo.seedIfEmpty();
    }
}