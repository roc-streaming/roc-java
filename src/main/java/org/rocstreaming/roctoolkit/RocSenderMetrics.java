package org.rocstreaming.roctoolkit;

import lombok.*;

/**
 * Sender metrics.
 * <p>
 * Holds sender-side metrics that are not specific to connection.
 * If multiple slots are used, each slot has its own metrics.
 *
 * @see RocSender
 */
@Getter
@Builder(builderClassName = "Builder", toBuilder = true)
@ToString
@EqualsAndHashCode
public class RocSenderMetrics {

    /**
     * Number of active connections.
     */
    private final int connectionCount;

    /**
     * Metrics for individual active connections.
     */
    private final RocConnectionMetrics[] connectionMetrics;

    public RocSenderMetrics(int connectionCount, RocConnectionMetrics[] connectionMetrics) {
        this.connectionCount = connectionCount;
        this.connectionMetrics = connectionMetrics != null ? connectionMetrics : new RocConnectionMetrics[0];
    }
}
