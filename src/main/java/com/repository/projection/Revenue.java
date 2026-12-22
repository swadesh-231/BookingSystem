package com.repository.projection;

import java.math.BigDecimal;

public interface Revenue {

    long getBookingCount();

    BigDecimal getTotal();
}
