package com.example.util

import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.floor
import kotlin.math.ln
import kotlin.math.pow
import kotlin.math.sin
import kotlin.math.sqrt
import kotlin.math.tan

data class UtmCoordinate(
    val easting: Double,
    val northing: Double,
    val zone: Int,
    val hemisphere: String = "N"
) {
    fun zoneLabel(): String = "$zone$hemisphere"
    fun formattedSummary(): String =
        "Zone $zone$hemisphere | E: %.2f | N: %.2f".format(java.util.Locale.US, easting, northing)
}

object GeoUtmConverter {
    // WGS84 ellipsoid constants
    private const val A = 6378137.0
    private const val F = 1.0 / 298.257223563
    private const val K0 = 0.9996
    private val E2 = F * (2.0 - F)
    private val EP2 = E2 / (1.0 - E2)

    fun latLonToUtm(latitude: Double, longitude: Double): UtmCoordinate {
        val clampedLat = latitude.coerceIn(-80.0, 84.0)
        val normalizedLon = ((longitude + 180.0) % 360.0 + 360.0) % 360.0 - 180.0

        var zone = floor((normalizedLon + 180.0) / 6.0).toInt() + 1
        // Special Norway / Svalbard zones
        if (clampedLat >= 56.0 && clampedLat < 64.0 && normalizedLon >= 3.0 && normalizedLon < 12.0) {
            zone = 32
        }

        val latRad = clampedLat * PI / 180.0
        val lonRad = normalizedLon * PI / 180.0
        val lonOriginDeg = (zone - 1) * 6.0 - 180.0 + 3.0
        val lonOriginRad = lonOriginDeg * PI / 180.0

        val n = A / sqrt(1.0 - E2 * sin(latRad).pow(2))
        val t = tan(latRad).pow(2)
        val c = EP2 * cos(latRad).pow(2)
        val aCoeff = cos(latRad) * (lonRad - lonOriginRad)

        val e4 = E2 * E2
        val e6 = e4 * E2
        val m = A * (
            (1.0 - E2 / 4.0 - 3.0 * e4 / 64.0 - 5.0 * e6 / 256.0) * latRad -
                (3.0 * E2 / 8.0 + 3.0 * e4 / 32.0 + 45.0 * e6 / 1024.0) * sin(2.0 * latRad) +
                (15.0 * e4 / 256.0 + 45.0 * e6 / 1024.0) * sin(4.0 * latRad) -
                (35.0 * e6 / 3072.0) * sin(6.0 * latRad)
            )

        val easting = K0 * n * (
            aCoeff +
                (1.0 - t + c) * aCoeff.pow(3) / 6.0 +
                (5.0 - 18.0 * t + t * t + 72.0 * c - 58.0 * EP2) * aCoeff.pow(5) / 120.0
            ) + 500000.0

        var northing = K0 * (
            m + n * tan(latRad) * (
                aCoeff * aCoeff / 2.0 +
                    (5.0 - t + 9.0 * c + 4.0 * c * c) * aCoeff.pow(4) / 24.0 +
                    (61.0 - 58.0 * t + t * t + 600.0 * c - 330.0 * EP2) * aCoeff.pow(6) / 720.0
                )
            )

        val hemisphere = if (clampedLat >= 0) "N" else "S"
        if (clampedLat < 0) {
            northing += 10000000.0
        }

        return UtmCoordinate(
            easting = easting,
            northing = northing,
            zone = zone,
            hemisphere = hemisphere
        )
    }

    fun haversineMeters(lat1: Double, lon1: Double, lat2: Double, lon2: Double): Double {
        val r = 6371000.0
        val dLat = (lat2 - lat1) * PI / 180.0
        val dLon = (lon2 - lon1) * PI / 180.0
        val a = sin(dLat / 2).pow(2) +
            cos(lat1 * PI / 180.0) * cos(lat2 * PI / 180.0) * sin(dLon / 2).pow(2)
        val c = 2 * kotlin.math.atan2(sqrt(a), sqrt(1 - a))
        return r * c
    }

    fun utmToLatLon(easting: Double, northing: Double, zone: Int, isNorthern: Boolean = true): Pair<Double, Double> {
        val x = easting - 500000.0
        val y = if (isNorthern) northing else northing - 10000000.0
        val e1 = (1.0 - sqrt(1.0 - E2)) / (1.0 + sqrt(1.0 - E2))
        val m = y / K0
        val mu = m / (A * (1.0 - E2 / 4.0 - 3.0 * E2 * E2 / 64.0 - 5.0 * E2.pow(3) / 256.0))

        val phi1 = mu +
            (3.0 * e1 / 2.0 - 27.0 * e1.pow(3) / 32.0) * sin(2.0 * mu) +
            (21.0 * e1 * e1 / 16.0 - 55.0 * e1.pow(4) / 32.0) * sin(4.0 * mu) +
            (151.0 * e1.pow(3) / 96.0) * sin(6.0 * mu)

        val n1 = A / sqrt(1.0 - E2 * sin(phi1).pow(2))
        val t1 = tan(phi1).pow(2)
        val c1 = EP2 * cos(phi1).pow(2)
        val r1 = A * (1.0 - E2) / (1.0 - E2 * sin(phi1).pow(2)).pow(1.5)
        val d = x / (n1 * K0)

        val latRad = phi1 - (n1 * tan(phi1) / r1) * (
            d * d / 2.0 -
                (5.0 + 3.0 * t1 + 10.0 * c1 - 4.0 * c1 * c1 - 9.0 * EP2) * d.pow(4) / 24.0 +
                (61.0 + 90.0 * t1 + 298.0 * c1 + 45.0 * t1 * t1 - 252.0 * EP2 - 3.0 * c1 * c1) * d.pow(6) / 720.0
            )
        val lonOrigin = (zone - 1) * 6.0 - 180.0 + 3.0
        val lonRad = (
            d -
                (1.0 + 2.0 * t1 + c1) * d.pow(3) / 6.0 +
                (5.0 - 2.0 * c1 + 28.0 * t1 - 3.0 * c1 * c1 + 8.0 * EP2 + 24.0 * t1 * t1) * d.pow(5) / 120.0
            ) / cos(phi1)

        return (latRad * 180.0 / PI) to (lonOrigin + lonRad * 180.0 / PI)
    }

    @Suppress("unused")
    private fun unusedLnGuard(v: Double): Double = ln(v)
}
