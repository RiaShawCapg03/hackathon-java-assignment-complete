package com.fulfilment.application.monolith.warehouses.domain.usecases;

import com.fulfilment.application.monolith.warehouses.domain.models.Warehouse;
import com.fulfilment.application.monolith.warehouses.domain.models.WarehouseSearchCriteria;
import com.fulfilment.application.monolith.warehouses.domain.ports.SearchWarehouseOperation;
import com.fulfilment.application.monolith.warehouses.domain.ports.WarehouseStore;
import jakarta.enterprise.context.ApplicationScoped;
import java.util.List;

@ApplicationScoped
public class SearchWarehouseUseCase implements SearchWarehouseOperation {

  private final WarehouseStore warehouseStore;

  public SearchWarehouseUseCase(WarehouseStore warehouseStore) {
    this.warehouseStore = warehouseStore;
  }

  @Override
  public List<Warehouse> search(WarehouseSearchCriteria criteria) {
    if (criteria == null) {
      throw new IllegalArgumentException("Search criteria must be provided");
    }

    // Validation of the individual parameters happens in WarehouseSearchCriteria.of(), which
    // is what turns raw query parameters into a criteria object.
    return warehouseStore.search(criteria);
  }
}
