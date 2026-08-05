package com.fulfilment.application.monolith.warehouses.domain.models;

/**
 * Filter, sort and pagination options for a warehouse search.
 *
 * <p>Every filter is optional — a null field means "do not filter on this". The sort and
 * pagination fields are always populated: {@link #of} substitutes the documented defaults
 * for anything the caller left out, so consumers never deal with nulls there.
 */
public record WarehouseSearchCriteria(
    String location,
    Integer minCapacity,
    Integer maxCapacity,
    SortField sortBy,
    SortOrder sortOrder,
    int page,
    int pageSize) {

  public enum SortField {
    CREATED_AT("createdAt"),
    CAPACITY("capacity");

    private final String parameterValue;

    SortField(String parameterValue) {
      this.parameterValue = parameterValue;
    }

    public String parameterValue() {
      return parameterValue;
    }

    static SortField from(String value) {
      for (SortField field : values()) {
        if (field.parameterValue.equalsIgnoreCase(value)) {
          return field;
        }
      }
      throw new IllegalArgumentException(
          "sortBy must be one of 'createdAt' or 'capacity', but was '" + value + "'");
    }
  }

  public enum SortOrder {
    ASC,
    DESC;

    static SortOrder from(String value) {
      for (SortOrder order : values()) {
        if (order.name().equalsIgnoreCase(value)) {
          return order;
        }
      }
      throw new IllegalArgumentException(
          "sortOrder must be one of 'asc' or 'desc', but was '" + value + "'");
    }
  }

  public static final int DEFAULT_PAGE_SIZE = 10;
  public static final int MAX_PAGE_SIZE = 100;

  /**
   * Builds criteria from raw query parameters, applying defaults and rejecting values the
   * API contract does not allow.
   */
  public static WarehouseSearchCriteria of(
      String location,
      Integer minCapacity,
      Integer maxCapacity,
      String sortBy,
      String sortOrder,
      Integer page,
      Integer pageSize) {

    var resolvedSortBy = sortBy == null ? SortField.CREATED_AT : SortField.from(sortBy);
    var resolvedSortOrder = sortOrder == null ? SortOrder.ASC : SortOrder.from(sortOrder);
    var resolvedPage = page == null ? 0 : page;
    var resolvedPageSize = pageSize == null ? DEFAULT_PAGE_SIZE : pageSize;

    if (minCapacity != null && minCapacity < 0) {
      throw new IllegalArgumentException("minCapacity cannot be negative");
    }
    if (maxCapacity != null && maxCapacity < 0) {
      throw new IllegalArgumentException("maxCapacity cannot be negative");
    }
    if (minCapacity != null && maxCapacity != null && minCapacity > maxCapacity) {
      throw new IllegalArgumentException(
          "minCapacity (" + minCapacity + ") cannot be greater than maxCapacity (" + maxCapacity + ")");
    }
    if (resolvedPage < 0) {
      throw new IllegalArgumentException("page cannot be negative");
    }
    if (resolvedPageSize < 1) {
      throw new IllegalArgumentException("pageSize must be at least 1");
    }
    if (resolvedPageSize > MAX_PAGE_SIZE) {
      throw new IllegalArgumentException(
          "pageSize cannot exceed " + MAX_PAGE_SIZE + ", but was " + resolvedPageSize);
    }

    return new WarehouseSearchCriteria(
        blankToNull(location),
        minCapacity,
        maxCapacity,
        resolvedSortBy,
        resolvedSortOrder,
        resolvedPage,
        resolvedPageSize);
  }

  private static String blankToNull(String value) {
    return value == null || value.isBlank() ? null : value;
  }
}
