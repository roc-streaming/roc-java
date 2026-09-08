package org.rocstreaming.roctoolkit;

import lombok.*;

/**
 * Receiver metrics.
 * <p>
 * Holds receiver-side metrics that are not specific to connection.
 * If multiple slots are used, each slot has its own metrics.
 *
 * @see RocReceiver
 */
@Getter
@Builder(builderClassName = "Builder", toBuilder = true)
@ToString
@EqualsAndHashCode
public class RocReceiverMetrics {

    /**
     * Number of active connections.
     */
    private final int connectionCount;

    /**
     * Metrics for individual active connections.
     */
    private final RocConnectionMetrics[] connectionMetrics;

    public RocReceiverMetrics(int connectionCount, RocConnectionMetrics[] connectionMetrics) {
        this.connectionCount = connectionCount;
        this.connectionMetrics = connectionMetrics != null ? connectionMetrics : new RocConnectionMetrics[0];
    }
}
