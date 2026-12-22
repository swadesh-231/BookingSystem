package com.dto.inventory;

import java.math.BigDecimal;
import java.time.Instant;
import java.time.LocalDate;

public record InventoryResponse(Long id, LocalDate date, int bookedCount, int reservedCount, int totalCount,
                                BigDecimal surgeFactor, BigDecimal price, boolean closed,
                                Instant createdAt, Instant updatedAt) {
}
