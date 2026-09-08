package org.rocstreaming.roctoolkit;

import java.time.Duration;
import lombok.*;

/**
 * Connection metrics.
 * <p>
 * Holds metrics for a single connection between sender and receiver.
 */
@Getter
@Builder(builderClassName = "Builder", toBuilder = true)
@ToString
@EqualsAndHashCode
public class RocConnectionMetrics {

    /**
     * Estimated end-to-end latency.
     */
    private final Duration e2eLatency;

    public RocConnectionMetrics(Duration e2eLatency) {
        this.e2eLatency = e2eLatency;
    }

    RocConnectionMetrics(long e2eLatencyNanos) {
        this(Duration.ofNanos(e2eLatencyNanos));
    }
}
