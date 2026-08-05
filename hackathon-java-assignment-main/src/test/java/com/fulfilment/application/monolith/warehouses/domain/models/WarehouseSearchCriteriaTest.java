package com.fulfilment.application.monolith.warehouses.domain.models;

import static org.junit.jupiter.api.Assertions.*;

import com.fulfilment.application.monolith.warehouses.domain.models.WarehouseSearchCriteria.SortField;
import com.fulfilment.application.monolith.warehouses.domain.models.WarehouseSearchCriteria.SortOrder;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;
import org.junit.jupiter.params.provider.ValueSource;

/**
 * Defaults and validation for the search parameters.
 *
 * Deliberately a plain JUnit test — this logic has no dependency on CDI, the database or
 * the REST layer, so it does not need a Quarkus container and runs in milliseconds.
 */
public class WarehouseSearchCriteriaTest {

  private static WarehouseSearchCriteria of(
      String location,
      Integer minCapacity,
      Integer maxCapacity,
      String sortBy,
      String sortOrder,
      Integer page,
      Integer pageSize) {
    return WarehouseSearchCriteria.of(
        location, minCapacity, maxCapacity, sortBy, sortOrder, page, pageSize);
  }

  @Test
  public void testAllParametersAreOptionalAndDefaultsApply() {
    var criteria = of(null, null, null, null, null, null, null);

    assertNull(criteria.location());
    assertNull(criteria.minCapacity());
    assertNull(criteria.maxCapacity());
    assertEquals(SortField.CREATED_AT, criteria.sortBy(), "sortBy should default to createdAt");
    assertEquals(SortOrder.ASC, criteria.sortOrder(), "sortOrder should default to asc");
    assertEquals(0, criteria.page(), "page should default to 0");
    assertEquals(10, criteria.pageSize(), "pageSize should default to 10");
  }

  @Test
  public void testBlankLocationIsTreatedAsNoFilter() {
    assertNull(of("   ", null, null, null, null, null, null).location());
  }

  @ParameterizedTest
  @CsvSource({"createdAt,CREATED_AT", "capacity,CAPACITY", "CAPACITY,CAPACITY", "CreatedAt,CREATED_AT"})
  public void testSortByIsParsedCaseInsensitively(String parameter, SortField expected) {
    assertEquals(expected, of(null, null, null, parameter, null, null, null).sortBy());
  }

  @ParameterizedTest
  @CsvSource({"asc,ASC", "desc,DESC", "DESC,DESC", "Asc,ASC"})
  public void testSortOrderIsParsedCaseInsensitively(String parameter, SortOrder expected) {
    assertEquals(expected, of(null, null, null, null, parameter, null, null).sortOrder());
  }

  @ParameterizedTest
  @ValueSource(strings = {"name", "stock", "createdat ", ""})
  public void testUnknownSortFieldIsRejected(String parameter) {
    var exception =
        assertThrows(
            IllegalArgumentException.class, () -> of(null, null, null, parameter, null, null, null));
    assertTrue(exception.getMessage().contains("sortBy"));
  }

  @ParameterizedTest
  @ValueSource(strings = {"ascending", "up", "rand"})
  public void testUnknownSortOrderIsRejected(String parameter) {
    var exception =
        assertThrows(
            IllegalArgumentException.class, () -> of(null, null, null, null, parameter, null, null));
    assertTrue(exception.getMessage().contains("sortOrder"));
  }

  @Test
  public void testPageSizeAboveMaximumIsRejected() {
    var exception =
        assertThrows(
            IllegalArgumentException.class, () -> of(null, null, null, null, null, null, 101));
    assertTrue(exception.getMessage().contains("100"));

    assertEquals(100, of(null, null, null, null, null, null, 100).pageSize(), "100 is allowed");
  }

  @ParameterizedTest
  @ValueSource(ints = {0, -1})
  public void testNonPositivePageSizeIsRejected(int pageSize) {
    assertThrows(
        IllegalArgumentException.class, () -> of(null, null, null, null, null, null, pageSize));
  }

  @Test
  public void testNegativePageIsRejected() {
    assertThrows(IllegalArgumentException.class, () -> of(null, null, null, null, null, -1, null));
  }

  @Test
  public void testMinCapacityAboveMaxCapacityIsRejected() {
    var exception =
        assertThrows(IllegalArgumentException.class, () -> of(null, 80, 40, null, null, null, null));
    assertTrue(exception.getMessage().contains("minCapacity"));

    assertDoesNotThrow(() -> of(null, 40, 40, null, null, null, null), "equal bounds are valid");
  }

  @Test
  public void testNegativeCapacityBoundsAreRejected() {
    assertThrows(
        IllegalArgumentException.class, () -> of(null, -1, null, null, null, null, null));
    assertThrows(
        IllegalArgumentException.class, () -> of(null, null, -1, null, null, null, null));
  }
}
