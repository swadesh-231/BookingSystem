package com.repository;

import lombok.RequiredArgsConstructor;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Repository;

import java.math.BigDecimal;
import java.util.List;

@Repository
@RequiredArgsConstructor
public class InventoryPriceRepository {

    private static final int BATCH_SIZE = 500;

    private final JdbcTemplate jdbcTemplate;

    public void update(List<PriceChange> changes) {
        jdbcTemplate.batchUpdate("update inventory set price = ?, updated_at = now() where id = ?",
                changes, BATCH_SIZE, (statement, change) -> {
                    statement.setBigDecimal(1, change.price());
                    statement.setLong(2, change.inventoryId());
                });
    }

    public record PriceChange(Long inventoryId, BigDecimal price) {
    }
}
