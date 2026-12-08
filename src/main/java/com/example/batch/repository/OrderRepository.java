package com.example.batch.repository;

import com.example.batch.model.Order;
import org.springframework.data.jpa.repository.JpaRepository;

/**
 * REPOSITORY pattern: the rest of the code talks to this interface,
 * never to the EntityManager or SQL. Spring Data provides the
 * implementation (save, findAll, count, ...) at runtime.
 */
public interface OrderRepository extends JpaRepository<Order, Long> {
}
