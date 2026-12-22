package com.service.impl.pricing;

import com.entity.Inventory;
import com.entity.Room;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;

import java.math.BigDecimal;
import java.time.Clock;
import java.time.Instant;
import java.time.LocalDate;
import java.time.ZoneId;
import java.util.List;
import java.util.Set;

import static org.assertj.core.api.Assertions.assertThat;

class PriceCalculatorTests {

    private static final ZoneId INDIA = ZoneId.of("Asia/Kolkata");
    private static final LocalDate TODAY = LocalDate.of(2026, 3, 1);
    private static final LocalDate HOLIDAY = LocalDate.of(2026, 3, 3);
    private static final LocalDate LATER = TODAY.plusDays(30);

    private final Clock clock = Clock.fixed(Instant.parse("2026-02-28T20:00:00Z"), INDIA);
    private final PriceCalculator priceCalculator = new PriceCalculator(List.of(
            new SurgePricingStrategy(), new OccupancyPricingStrategy(), new UrgencyPricingStrategy(clock),
            new HolidayPricingStrategy(new PricingProperties(Set.of(HOLIDAY)))));

    @Test
    void chargesBasePriceWithoutAnyRule() {
        assertThat(price("1000.00", "1", 0, 10, LATER)).isEqualTo("1000.00");
    }

    @ParameterizedTest
    @CsvSource({"8, 10, 1000.00", "9, 10, 1200.00", "4, 5, 1000.00", "5, 5, 1200.00", "81, 100, 1200.00", "0, 1, 1000.00",
            "1, 1, 1200.00"})
    void raisesPriceAboveEightyPercentOccupancy(int booked, int total, String expected) {
        assertThat(price("1000.00", "1", booked, total, LATER)).isEqualTo(expected);
    }

    @ParameterizedTest
    @CsvSource({"0, 1150.00", "1, 1150.00", "6, 1150.00", "7, 1000.00"})
    void raisesPriceForTheNextSevenDays(int daysAhead, String expected) {
        LocalDate date = TODAY.plusDays(daysAhead);

        assertThat(price("1000.00", "1", 0, 10, date)).isEqualTo(expected);
    }

    @Test
    void raisesPriceOnConfiguredHolidaysOnly() {
        assertThat(price("1000.00", "1", 0, 10, HOLIDAY)).isEqualTo("1437.50");
        assertThat(price("1000.00", "1", 0, 10, HOLIDAY.plusDays(1))).isEqualTo("1150.00");
    }

    @Test
    void combinesAllRules() {
        assertThat(price("1000.00", "1.50", 9, 10, HOLIDAY)).isEqualTo("2587.50");
    }

    @ParameterizedTest
    @CsvSource({"0.10, 1.05, 0.11", "0.10, 1.04, 0.10", "33.33, 1.15, 38.33"})
    void roundsHalfUpAfterTheLastStep(String basePrice, String surge, String expected) {
        assertThat(price(basePrice, surge, 0, 10, LATER)).isEqualTo(expected);
    }

    private String price(String basePrice, String surge, int booked, int total, LocalDate date) {
        Inventory inventory = Inventory.builder()
                .room(Room.builder().basePrice(new BigDecimal(basePrice)).build())
                .surgeFactor(new BigDecimal(surge))
                .bookedCount(booked)
                .totalCount(total)
                .date(date)
                .build();
        return priceCalculator.calculatePrice(inventory).toPlainString();
    }
}
