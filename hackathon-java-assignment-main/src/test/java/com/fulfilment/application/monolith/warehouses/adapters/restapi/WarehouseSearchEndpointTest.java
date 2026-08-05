package com.fulfilment.application.monolith.warehouses.adapters.restapi;

import static io.restassured.RestAssured.given;
import static org.hamcrest.Matchers.*;

import com.fulfilment.application.monolith.warehouses.adapters.database.DbWarehouse;
import io.quarkus.test.junit.QuarkusTest;
import io.restassured.response.ValidatableResponse;
import jakarta.inject.Inject;
import jakarta.persistence.EntityManager;
import jakarta.transaction.Transactional;
import java.time.LocalDateTime;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

/**
 * Integration tests for GET /warehouse/search.
 *
 * Named *Test rather than *IT on purpose: it is a @QuarkusTest against H2, so surefire
 * should run it as part of `mvnw clean test` rather than leaving it to failsafe.
 */
@QuarkusTest
public class WarehouseSearchEndpointTest {

  private static final String PATH = "/warehouse/search";

  @Inject EntityManager em;

  @BeforeEach
  @Transactional
  public void setup() {
    // import.sql re-seeds MWH.001/012/023 on every boot, so start from a known set.
    em.createQuery("DELETE FROM DbWarehouse").executeUpdate();

    seed("SRCH-A", "AMSTERDAM-001", 100, LocalDateTime.of(2024, 1, 1, 0, 0), null);
    seed("SRCH-B", "AMSTERDAM-001", 50, LocalDateTime.of(2024, 2, 1, 0, 0), null);
    seed("SRCH-C", "AMSTERDAM-001", 75, LocalDateTime.of(2024, 3, 1, 0, 0), null);
    seed("SRCH-D", "ZWOLLE-001", 40, LocalDateTime.of(2024, 4, 1, 0, 0), null);
    seed("SRCH-E", "TILBURG-001", 30, LocalDateTime.of(2024, 5, 1, 0, 0), null);
    seed(
        "SRCH-ARCHIVED",
        "AMSTERDAM-001",
        90,
        LocalDateTime.of(2024, 6, 1, 0, 0),
        LocalDateTime.of(2024, 7, 1, 0, 0));
  }

  private void seed(
      String code, String location, int capacity, LocalDateTime createdAt, LocalDateTime archivedAt) {
    var warehouse = new DbWarehouse();
    warehouse.businessUnitCode = code;
    warehouse.location = location;
    warehouse.capacity = capacity;
    warehouse.stock = 5;
    warehouse.createdAt = createdAt;
    warehouse.archivedAt = archivedAt;
    em.persist(warehouse);
  }

  private ValidatableResponse search(Object... queryParams) {
    var request = given();
    for (int i = 0; i < queryParams.length; i += 2) {
      request = request.queryParam((String) queryParams[i], queryParams[i + 1]);
    }
    return request.when().get(PATH).then();
  }

  @Test
  public void testWithoutFiltersReturnsAllActiveWarehousesSortedByCreatedAt() {
    search()
        .statusCode(200)
        // default sort is createdAt ascending
        .body("businessUnitCode", contains("SRCH-A", "SRCH-B", "SRCH-C", "SRCH-D", "SRCH-E"));
  }

  @Test
  public void testArchivedWarehousesAreNeverReturned() {
    search().statusCode(200).body("businessUnitCode", not(hasItem("SRCH-ARCHIVED")));

    // Not even when they match every other filter
    search("location", "AMSTERDAM-001", "minCapacity", 90, "maxCapacity", 90)
        .statusCode(200)
        .body("businessUnitCode", empty());
  }

  @Test
  public void testFilterByLocation() {
    search("location", "AMSTERDAM-001")
        .statusCode(200)
        .body("businessUnitCode", containsInAnyOrder("SRCH-A", "SRCH-B", "SRCH-C"));
  }

  @Test
  public void testFilterByMinCapacityIsInclusive() {
    search("minCapacity", 50)
        .statusCode(200)
        .body("businessUnitCode", containsInAnyOrder("SRCH-A", "SRCH-B", "SRCH-C"));
  }

  @Test
  public void testFilterByMaxCapacityIsInclusive() {
    search("maxCapacity", 50)
        .statusCode(200)
        .body("businessUnitCode", containsInAnyOrder("SRCH-B", "SRCH-D", "SRCH-E"));
  }

  @Test
  public void testMultipleFiltersUseAndLogic() {
    search("location", "AMSTERDAM-001", "minCapacity", 60, "maxCapacity", 100)
        .statusCode(200)
        .body("businessUnitCode", containsInAnyOrder("SRCH-A", "SRCH-C"));

    // A location that matches nothing in the capacity range yields an empty list, not an error
    search("location", "ZWOLLE-001", "minCapacity", 60).statusCode(200).body("$", empty());
  }

  @Test
  public void testSortByCapacityDescending() {
    search("sortBy", "capacity", "sortOrder", "desc")
        .statusCode(200)
        .body("businessUnitCode", contains("SRCH-A", "SRCH-C", "SRCH-B", "SRCH-D", "SRCH-E"));
  }

  @Test
  public void testSortByCapacityAscending() {
    search("sortBy", "capacity", "sortOrder", "asc")
        .statusCode(200)
        .body("capacity", contains(30, 40, 50, 75, 100));
  }

  @Test
  public void testPaginationWalksTheWholeResultSet() {
    search("pageSize", 2, "page", 0)
        .statusCode(200)
        .body("businessUnitCode", contains("SRCH-A", "SRCH-B"));

    search("pageSize", 2, "page", 1)
        .statusCode(200)
        .body("businessUnitCode", contains("SRCH-C", "SRCH-D"));

    search("pageSize", 2, "page", 2)
        .statusCode(200)
        .body("businessUnitCode", contains("SRCH-E"));

    // Past the end is an empty page, not a 404
    search("pageSize", 2, "page", 99).statusCode(200).body("$", empty());
  }

  @Test
  public void testPaginationAppliesAfterFiltering() {
    search("location", "AMSTERDAM-001", "sortBy", "capacity", "sortOrder", "desc", "pageSize", 1, "page", 1)
        .statusCode(200)
        .body("businessUnitCode", contains("SRCH-C"));
  }

  @Test
  public void testInvalidParametersAreRejectedWith400() {
    search("pageSize", 101).statusCode(400);
    search("pageSize", 0).statusCode(400);
    search("page", -1).statusCode(400);
    search("sortBy", "stock").statusCode(400);
    search("sortOrder", "sideways").statusCode(400);
    search("minCapacity", 80, "maxCapacity", 40).statusCode(400);
  }

  @Test
  public void testSearchPathIsNotShadowedByTheGetByIdEndpoint() {
    // /warehouse/{id} would answer 404 for the literal id "search"
    search().statusCode(200).body("$", hasSize(5));
  }
}
