package com.multimediadev.tablet.gps

import com.multimediadev.shared.GpsLocationPayload

/**
 * Pont pour accessoire GPS autonome (traceur LTE / MQTT / SMS) permettant de localiser
 * la voiture et d'ouvrir directement les coordonnées dans Google Maps sur le téléphone.
 */
class GpsAccessoryBridge {
    fun parseTrackerPayload(lat: Double, lng: Double, speed: Float, satellites: Int): GpsLocationPayload {
        return GpsLocationPayload(
            latitude = lat,
            longitude = lng,
            speedKmh = speed,
            satellites = satellites,
            sourceProtocol = "LTE_MQTT_BEACON",
            updatedAtIso = java.time.Instant.now().toString()
        )
    }
}
