package dev.tvsopen

import dev.tvsopen.protocol.DriverRegistry
import dev.tvsopen.protocol.JupiterDriver
import dev.tvsopen.protocol.NtorqDriver
import dev.tvsopen.protocol.VehicleModel

/**
 * One-time driver registration for the process.
 *
 * Called from [TvsApp.onCreate] and from the driver pin tests. Idempotent —
 * calling it twice leaves the registry with seven drivers, not fourteen.
 */
object Nucleus {
    fun init() {
        DriverRegistry.register(NtorqDriver(VehicleModel.NTORQ))
        DriverRegistry.register(NtorqDriver(VehicleModel.NTORQ_125_RACE))
        DriverRegistry.register(NtorqDriver(VehicleModel.NTORQ_150_TFT))
        DriverRegistry.register(JupiterDriver(VehicleModel.JUPITER_110))
        DriverRegistry.register(JupiterDriver(VehicleModel.JUPITER_125))
        DriverRegistry.register(NtorqDriver(VehicleModel.RAIDER_125))
        DriverRegistry.register(NtorqDriver(VehicleModel.RAIDER_180))
    }
}