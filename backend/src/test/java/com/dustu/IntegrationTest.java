package com.dustu;

import org.springframework.boot.resttestclient.autoconfigure.AutoConfigureRestTestClient;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.test.context.SpringBootTest.WebEnvironment;
import org.springframework.boot.testcontainers.service.connection.ServiceConnection;
import org.springframework.test.context.ActiveProfiles;
import org.testcontainers.postgresql.PostgreSQLContainer;
import org.testcontainers.utility.DockerImageName;

/**
 * Entegrasyon testlerinin üst sınıfı. Veritabanı bir kez açılır ve bütün test sınıfları onu paylaşır;
 * testler bitince Testcontainers kapatır.
 */
@SpringBootTest(webEnvironment = WebEnvironment.RANDOM_PORT)
@AutoConfigureRestTestClient
@ActiveProfiles("test")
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
}
