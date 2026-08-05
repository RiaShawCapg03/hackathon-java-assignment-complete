package com.fulfilment.application.monolith.warehouses.domain.ports;

import com.fulfilment.application.monolith.warehouses.domain.models.Warehouse;
import com.fulfilment.application.monolith.warehouses.domain.models.WarehouseSearchCriteria;
import java.util.List;

public interface WarehouseStore {

  List<Warehouse> getAll();

  /** Active (non-archived) warehouses matching every filter in {@code criteria}. */
  List<Warehouse> search(WarehouseSearchCriteria criteria);

  void create(Warehouse warehouse);

  void update(Warehouse warehouse);

  void remove(Warehouse warehouse);

  Warehouse findByBusinessUnitCode(String buCode);
}
