package com.fulfilment.application.monolith.warehouses.adapters.restapi;

import static io.restassured.RestAssured.given;
import static org.hamcrest.CoreMatchers.containsString;
import static org.hamcrest.Matchers.contains;

import io.quarkus.test.common.WithTestResource;
import io.quarkus.test.junit.QuarkusIntegrationTest;
import org.junit.jupiter.api.Test;

@QuarkusIntegrationTest
@WithTestResource(value = PostgresTestResource.class, restrictToAnnotatedClass = true)
public class WarehouseEndpointIT {

  @Test
  public void testSimpleListWarehouses() {

    final String path = "warehouse";

    // List all, should have all 3 products the database has initially:
    given()
        .when()
        .get(path)
        .then()
        .statusCode(200)
        .body(containsString("MWH.001"), containsString("MWH.012"), containsString("MWH.023"));
  }

  /**
   * The search endpoint against the packaged application on a real PostgreSQL, which
   * exercises the generated query on the production database rather than H2.
   * Data comes from import.sql: MWH.001/ZWOLLE-001/100, MWH.012/AMSTERDAM-001/50,
   * MWH.023/TILBURG-001/30 — none archived.
   */
  @Test
  public void testSearchWarehousesFiltersSortsAndPaginates() {
    final String path = "warehouse/search";

    given()
        .queryParam("location", "AMSTERDAM-001")
        .when()
        .get(path)
        .then()
        .statusCode(200)
        .body("businessUnitCode", contains("MWH.012"));

    given()
        .queryParam("minCapacity", 50)
        .queryParam("sortBy", "capacity")
        .queryParam("sortOrder", "desc")
        .when()
        .get(path)
        .then()
        .statusCode(200)
        .body("businessUnitCode", contains("MWH.001", "MWH.012"));

    // Default sort is createdAt ascending, and import.sql seeds them newest-id-first:
    // MWH.023 (2021-02-01), MWH.012 (2023-07-01), MWH.001 (2024-07-01).
    given()
        .queryParam("pageSize", 2)
        .queryParam("page", 0)
        .when()
        .get(path)
        .then()
        .statusCode(200)
        .body("businessUnitCode", contains("MWH.023", "MWH.012"));

    given()
        .queryParam("pageSize", 2)
        .queryParam("page", 1)
        .when()
        .get(path)
        .then()
        .statusCode(200)
        .body("businessUnitCode", contains("MWH.001"));

    given().queryParam("pageSize", 101).when().get(path).then().statusCode(400);
  }

  @Test
  public void testSimpleCheckingArchivingWarehouses() {

    // Uncomment the following lines to test the WarehouseResourceImpl implementation

    // final String path = "warehouse";

    // List all, should have all 3 products the database has initially:
    // given()
    //     .when()
    //     .get(path)
    //     .then()
    //     .statusCode(200)
    //     .body(
    //         containsString("MWH.001"),
    //         containsString("MWH.012"),
    //         containsString("MWH.023"),
    //         containsString("ZWOLLE-001"),
    //         containsString("AMSTERDAM-001"),
    //         containsString("TILBURG-001"));

    // // Archive the ZWOLLE-001:
    // given().when().delete(path + "/1").then().statusCode(204);

    // // List all, ZWOLLE-001 should be missing now:
    // given()
    //     .when()
    //     .get(path)
    //     .then()
    //     .statusCode(200)
    //     .body(
    //         not(containsString("ZWOLLE-001")),
    //         containsString("AMSTERDAM-001"),
    //         containsString("TILBURG-001"));
  }
}
