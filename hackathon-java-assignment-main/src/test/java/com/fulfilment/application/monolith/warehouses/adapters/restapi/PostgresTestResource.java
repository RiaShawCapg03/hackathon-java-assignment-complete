package com.fulfilment.application.monolith.warehouses.adapters.restapi;

import io.quarkus.test.common.QuarkusTestResourceLifecycleManager;
import java.util.Map;
import org.testcontainers.containers.PostgreSQLContainer;

/**
 * Throwaway PostgreSQL for the @QuarkusIntegrationTest.
 *
 * Unlike @QuarkusTest, an integration test runs the packaged application under the prod
 * profile, so it uses the real datasource from application.properties (localhost:15432)
 * rather than the H2 one. The config returned from start() is handed to the application
 * under test as system properties, which outrank application.properties.
 */
public class PostgresTestResource implements QuarkusTestResourceLifecycleManager {

  private PostgreSQLContainer<?> postgres;

  @Override
  public Map<String, String> start() {
    postgres = new PostgreSQLContainer<>("postgres:16-alpine");
    postgres.start();

    return Map.of(
        "quarkus.datasource.db-kind", "postgresql",
        "quarkus.datasource.jdbc.url", postgres.getJdbcUrl(),
        "quarkus.datasource.username", postgres.getUsername(),
        "quarkus.datasource.password", postgres.getPassword());
  }

  @Override
  public void stop() {
    if (postgres != null) {
      postgres.stop();
    }
  }
}
