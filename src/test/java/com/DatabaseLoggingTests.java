package com;

import org.junit.jupiter.api.Test;
import org.slf4j.LoggerFactory;

import static org.assertj.core.api.Assertions.assertThat;

class DatabaseLoggingTests extends AcceptanceTest {

    @Test
    void doesNotPrintTheDatabaseAddressWhichCanCarryThePassword() {
        assertThat(LoggerFactory.getLogger("org.hibernate.orm.connections.pooling").isInfoEnabled()).isFalse();
    }
}
