package com.procureflow.notification.impl;

import java.time.Clock;
import java.time.Instant;
import java.time.LocalDateTime;
import java.time.ZoneId;
import java.time.ZoneOffset;

// A clock the tests can set, so stage times and "today" are exact instead of depending on the real time.
class MutableClock extends Clock {

    private LocalDateTime now;

    MutableClock(LocalDateTime now) {
        this.now = now;
    }

    void set(LocalDateTime newTime) {
        this.now = newTime;
    }

    @Override
    public Instant instant() {
        return now.toInstant(ZoneOffset.UTC);
    }

    @Override
    public ZoneId getZone() {
        return ZoneOffset.UTC;
    }

    @Override
    public Clock withZone(ZoneId zone) {
        return this;
    }
}
