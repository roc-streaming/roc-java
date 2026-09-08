package org.rocstreaming.roctoolkit;

import org.junit.jupiter.api.Test;

import java.time.Duration;

import static org.junit.jupiter.api.Assertions.*;

class RocMetricsTest {

    @Test
    void testConnectionMetrics() {
        Duration latency = Duration.ofMillis(50);
        RocConnectionMetrics fromDuration = new RocConnectionMetrics(latency);
        assertEquals(latency, fromDuration.getE2eLatency());

        RocConnectionMetrics fromNanos = new RocConnectionMetrics(50_000_000L);
        assertEquals(Duration.ofNanos(50_000_000L), fromNanos.getE2eLatency());
    }

    @Test
    void testSenderMetrics() {
        RocConnectionMetrics connMetric = new RocConnectionMetrics(Duration.ofMillis(10));
        RocSenderMetrics metrics = new RocSenderMetrics(1, new RocConnectionMetrics[]{connMetric});
        assertEquals(1, metrics.getConnectionCount());
        assertEquals(1, metrics.getConnectionMetrics().length);
        assertEquals(connMetric, metrics.getConnectionMetrics()[0]);

        RocSenderMetrics nullMetrics = new RocSenderMetrics(0, null);
        assertEquals(0, nullMetrics.getConnectionCount());
        assertNotNull(nullMetrics.getConnectionMetrics());
        assertEquals(0, nullMetrics.getConnectionMetrics().length);
    }

    @Test
    void testReceiverMetrics() {
        RocConnectionMetrics connMetric = new RocConnectionMetrics(Duration.ofMillis(10));
        RocReceiverMetrics metrics = new RocReceiverMetrics(1, new RocConnectionMetrics[]{connMetric});
        assertEquals(1, metrics.getConnectionCount());
        assertEquals(1, metrics.getConnectionMetrics().length);
        assertEquals(connMetric, metrics.getConnectionMetrics()[0]);

        RocReceiverMetrics nullMetrics = new RocReceiverMetrics(0, null);
        assertEquals(0, nullMetrics.getConnectionCount());
        assertNotNull(nullMetrics.getConnectionMetrics());
        assertEquals(0, nullMetrics.getConnectionMetrics().length);
    }
}
