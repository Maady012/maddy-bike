package dev.tvsopen.analytics.pipeline

import dev.tvsopen.protocol.DecodedFrame
import dev.tvsopen.session.Telemetry

/**
 * Interface for stream processors in the telemetry pipeline.
 * Each processor receives telemetry and can emit derived events.
 */
interface Processor {

    /**
     * Process a telemetry update.
     * @param telemetry Current decoded telemetry state
     * @param frame The raw frame that triggered this update (if any)
     */
    fun onTelemetry(telemetry: Telemetry, frame: DecodedFrame?)

    /**
     * Called when a ride starts.
     */
    fun onRideStart(telemetry: Telemetry) {}

    /**
     * Called when a ride ends.
     */
    fun onRideEnd(telemetry: Telemetry, rideSummary: Any?) {}

    /**
     * Called when connection state changes.
     */
    fun onConnectionChange(connected: Boolean) {}

    /**
     * Shutdown hook for cleanup.
     */
    fun shutdown() {}
}