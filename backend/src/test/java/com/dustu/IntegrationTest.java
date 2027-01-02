package com.dustu;

import org.junit.jupiter.api.BeforeEach;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.resttestclient.autoconfigure.AutoConfigureRestTestClient;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.test.context.SpringBootTest.WebEnvironment;
import org.springframework.boot.test.context.TestConfiguration;
import org.springframework.boot.testcontainers.service.connection.ServiceConnection;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Import;
import org.springframework.context.annotation.Primary;
import org.springframework.http.HttpHeaders;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.web.servlet.client.RestTestClient;
import org.testcontainers.postgresql.PostgreSQLContainer;
import org.testcontainers.utility.DockerImageName;

/**
 * Entegrasyon testlerinin üst sınıfı. Veritabanı bir kez açılır ve bütün test sınıfları onu paylaşır;
 * testler bitince Testcontainers kapatır.
 */
@SpringBootTest(webEnvironment = WebEnvironment.RANDOM_PORT)
@AutoConfigureRestTestClient
@ActiveProfiles("test")
@Import({TestAccounts.class, IntegrationTest.ClockOverride.class})
public abstract class IntegrationTest {

    /** compose.yaml dosyasındaki imajla aynı olmalı. */
    private static final DockerImageName POSTGRES_IMAGE =
            DockerImageName.parse("postgis/postgis:18-3.7").asCompatibleSubstituteFor("postgres");

    @ServiceConnection
    static final PostgreSQLContainer POSTGRES = new PostgreSQLContainer(POSTGRES_IMAGE)
            // İmajın yalnızca Intel sürümü var, Apple işlemcili Mac'te de bu sürüm açılır.
            .withCreateContainerCmdModifier(command -> command.withPlatform("linux/amd64"));

    static {
        POSTGRES.start();
    }

    @TestConfiguration(proxyBeanMethods = false)
    static class ClockOverride {

        @Bean
        @Primary
        TestClock testClock() {
            return new TestClock();
        }
    }

    @Autowired
    protected TestClock clock;

    @Autowired
    protected TestAccounts accounts;

    @Autowired
    protected RestTestClient client;

    @BeforeEach
    void resetClock() {
        clock.reset();
    }

    /** Verilen hesapla giriş yapmış istemci. */
    protected RestTestClient as(TestAccounts.Account account) {
        return client.mutate().defaultHeader(HttpHeaders.AUTHORIZATION, account.bearer()).build();
    }
}
