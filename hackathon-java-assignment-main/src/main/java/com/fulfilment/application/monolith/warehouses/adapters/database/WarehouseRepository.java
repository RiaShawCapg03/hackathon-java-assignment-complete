package com.fulfilment.application.monolith.warehouses.adapters.database;

import com.fulfilment.application.monolith.warehouses.domain.models.Warehouse;
import com.fulfilment.application.monolith.warehouses.domain.models.WarehouseSearchCriteria;
import com.fulfilment.application.monolith.warehouses.domain.ports.WarehouseStore;
import io.quarkus.hibernate.orm.panache.PanacheRepository;
import io.quarkus.panache.common.Page;
import io.quarkus.panache.common.Sort;
import jakarta.enterprise.context.ApplicationScoped;
import jakarta.transaction.Transactional;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

/**
 * The methods are @Transactional (REQUIRED) so the adapter carries its own persistence
 * context instead of depending on the caller to have opened one. Callers that already
 * run in a transaction — the REST resource, the use cases under test — simply join it,
 * so this changes nothing for them; callers on a bare thread get a transaction of their
 * own rather than a ContextNotActiveException.
 */
@ApplicationScoped
public class WarehouseRepository implements WarehouseStore, PanacheRepository<DbWarehouse> {

  @Override
  @Transactional
  public List<Warehouse> getAll() {
    return this.listAll().stream().map(DbWarehouse::toWarehouse).toList();
  }

  @Override
  @Transactional
  public List<Warehouse> search(WarehouseSearchCriteria criteria) {
    // Archived warehouses are never returned, so that predicate is not optional.
    List<String> predicates = new ArrayList<>(List.of("archivedAt is null"));
    Map<String, Object> parameters = new HashMap<>();

    if (criteria.location() != null) {
      predicates.add("location = :location");
      parameters.put("location", criteria.location());
    }
    if (criteria.minCapacity() != null) {
      predicates.add("capacity >= :minCapacity");
      parameters.put("minCapacity", criteria.minCapacity());
    }
    if (criteria.maxCapacity() != null) {
      predicates.add("capacity <= :maxCapacity");
      parameters.put("maxCapacity", criteria.maxCapacity());
    }

    Sort sort =
        criteria.sortOrder() == WarehouseSearchCriteria.SortOrder.DESC
            ? Sort.descending(criteria.sortBy().parameterValue())
            : Sort.ascending(criteria.sortBy().parameterValue());

    return find(String.join(" and ", predicates), sort, parameters)
        .page(Page.of(criteria.page(), criteria.pageSize()))
        .list()
        .stream()
        .map(DbWarehouse::toWarehouse)
        .toList();
  }

  @Override
  @Transactional
  public void create(Warehouse warehouse) {
    DbWarehouse dbWarehouse = new DbWarehouse();
    dbWarehouse.businessUnitCode = warehouse.businessUnitCode;
    dbWarehouse.location = warehouse.location;
    dbWarehouse.capacity = warehouse.capacity;
    dbWarehouse.stock = warehouse.stock;
    dbWarehouse.createdAt = warehouse.createdAt;
    dbWarehouse.archivedAt = warehouse.archivedAt;
    
    this.persist(dbWarehouse);
  }

  @Override
  @Transactional
  public void update(Warehouse warehouse) {
    DbWarehouse dbWarehouse = find("businessUnitCode", warehouse.businessUnitCode).firstResult();
    if (dbWarehouse == null) {
      throw new IllegalArgumentException(
          "Warehouse with business unit code '" + warehouse.businessUnitCode + "' does not exist");
    }

    dbWarehouse.location = warehouse.location;
    dbWarehouse.capacity = warehouse.capacity;
    dbWarehouse.stock = warehouse.stock;
    dbWarehouse.archivedAt = warehouse.archivedAt;

    // Mutating the managed entity keeps dirty checking, the @Version check and the
    // second-level cache in play — a bulk UPDATE bypasses all three, which lets a
    // concurrent writer silently overwrite fields it never read (lost update).
    getEntityManager().flush();
  }

  @Override
  public void remove(Warehouse warehouse) {
    // TODO Auto-generated method stub
    throw new UnsupportedOperationException("Unimplemented method 'remove'");
  }

  @Override
  @Transactional
  public Warehouse findByBusinessUnitCode(String buCode) {
    DbWarehouse dbWarehouse = find("businessUnitCode", buCode).firstResult();
    return dbWarehouse != null ? dbWarehouse.toWarehouse() : null;
  }
}
