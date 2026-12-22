package com.config;

import java.time.Clock;
import java.time.Duration;
import java.time.Instant;
import java.time.LocalDate;
import java.time.LocalTime;
import java.time.ZoneId;

public class MutableClock extends Clock {

    private final ZoneId zone;
    private volatile Instant fixedInstant;

    public MutableClock(ZoneId zone) {
        this.zone = zone;
    }

    public void setDate(LocalDate date) {
        setInstant(date.atTime(LocalTime.NOON).atZone(zone).toInstant());
    }

    public void setInstant(Instant instant) {
        fixedInstant = instant;
    }

    public void advance(Duration duration) {
        setInstant(instant().plus(duration));
    }

    public void reset() {
        fixedInstant = null;
    }

    @Override
    public Instant instant() {
        Instant fixed = fixedInstant;
        return fixed == null ? Instant.now() : fixed;
    }

    @Override
    public ZoneId getZone() {
        return zone;
    }

    @Override
    public Clock withZone(ZoneId zone) {
        return Clock.fixed(instant(), zone);
    }
}
