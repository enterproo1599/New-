package com.example.services

import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.util.LruCache
import com.example.BuildConfig
import com.google.android.gms.maps.model.UrlTileProvider
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import okhttp3.OkHttpClient
import okhttp3.Request
import java.io.File
import java.net.URL
import java.util.concurrent.TimeUnit
import kotlin.math.PI
import kotlin.math.atan
import kotlin.math.cos
import kotlin.math.floor
import kotlin.math.ln
import kotlin.math.pow
import kotlin.math.sinh
import kotlin.math.tan

enum class MapTilerStyle(
    val key: String,
    val labelAr: String,
    val pathSegment: String,
    val fileExt: String
) {
    HYBRID("hybrid", "قمر صناعي", "maps/hybrid/256", "jpg"),
    STREETS("streets", "خريطة شوارع", "maps/streets-v2/256", "png");

    fun next(): MapTilerStyle = when (this) {
        HYBRID -> STREETS
        STREETS -> HYBRID
    }
}

object MapTilerTileEngine {
    const val TILE_SIZE_PX = 256
    const val MIN_ZOOM = 3
    const val MAX_ZOOM = 19

    private val okHttp = OkHttpClient.Builder()
        .connectTimeout(8, TimeUnit.SECONDS)
        .readTimeout(10, TimeUnit.SECONDS)
        .build()

    private val memoryCache = object : LruCache<String, Bitmap>(120) {}

    fun configuredApiKey(rawKey: String = BuildConfig.MAPTILER_API_KEY): String? {
        val trimmed = rawKey.trim()
        if (trimmed.isBlank() ||
            trimmed.equals("UNSET", ignoreCase = true) ||
            trimmed.equals("MAPTILER_API_KEY_DEFAULT_VALUE", ignoreCase = true) ||
            trimmed.startsWith("YOUR_", ignoreCase = true)
        ) {
            return null
        }
        return trimmed
    }

    fun tileUrl(style: MapTilerStyle, z: Int, x: Int, y: Int, apiKey: String): String {
        val safeZ = z.coerceIn(0, MAX_ZOOM)
        val n = 1 shl safeZ
        val wrappedX = ((x % n) + n) % n
        val clampedY = y.coerceIn(0, n - 1)
        return "https://api.maptiler.com/${style.pathSegment}/$safeZ/$wrappedX/$clampedY.${style.fileExt}?key=$apiKey"
    }

    fun createGoogleMapsTileProvider(style: MapTilerStyle, apiKey: String): UrlTileProvider =
        object : UrlTileProvider(TILE_SIZE_PX, TILE_SIZE_PX) {
            override fun getTileUrl(x: Int, y: Int, zoom: Int): URL? {
                if (zoom < 0 || zoom > MAX_ZOOM || y < 0 || y >= (1 shl zoom)) return null
                return runCatching { URL(tileUrl(style, zoom, x, y, apiKey)) }.getOrNull()
            }
        }

    fun latLngToWorldPixel(lat: Double, lng: Double, zoom: Double): Pair<Double, Double> {
        val clampedLat = lat.coerceIn(-85.05112878, 85.05112878)
        val worldSize = TILE_SIZE_PX * 2.0.pow(zoom)
        val x = ((lng + 180.0) / 360.0) * worldSize
        val latRad = Math.toRadians(clampedLat)
        val mercY = ln(tan(latRad) + 1.0 / cos(latRad))
        val y = (1.0 - mercY / PI) / 2.0 * worldSize
        return x to y
    }

    fun worldPixelToLatLng(px: Double, py: Double, zoom: Double): Pair<Double, Double> {
        val worldSize = TILE_SIZE_PX * 2.0.pow(zoom)
        val lng = ((px / worldSize) * 360.0) - 180.0
        val n = PI - (2.0 * PI * (py / worldSize))
        val lat = Math.toDegrees(atan(sinh(n)))
        return lat.coerceIn(-85.05112878, 85.05112878) to lng.coerceIn(-180.0, 180.0)
    }

    fun latLngToTileXY(lat: Double, lng: Double, zoomInt: Int): Pair<Int, Int> {
        val z = zoomInt.coerceIn(0, MAX_ZOOM)
        val (wx, wy) = latLngToWorldPixel(lat, lng, z.toDouble())
        val n = 1 shl z
        val tx = floor(wx / TILE_SIZE_PX).toInt().coerceIn(0, n - 1)
        val ty = floor(wy / TILE_SIZE_PX).toInt().coerceIn(0, n - 1)
        return tx to ty
    }

    fun fitCenterAndZoom(
        points: List<Pair<Double, Double>>,
        viewportWidthPx: Float,
        viewportHeightPx: Float
    ): Pair<Pair<Double, Double>, Float> {
        if (points.isEmpty()) return (28.1099 to 30.7503) to 6.5f
        val minLat = points.minOf { it.first }
        val maxLat = points.maxOf { it.first }
        val minLng = points.minOf { it.second }
        val maxLng = points.maxOf { it.second }
        val centerLat = (minLat + maxLat) / 2.0
        val centerLng = (minLng + maxLng) / 2.0

        val w = viewportWidthPx.coerceAtLeast(360f) * 0.78
        val h = viewportHeightPx.coerceAtLeast(360f) * 0.78

        for (z in 17 downTo 5) {
            val (px1, py1) = latLngToWorldPixel(maxLat, minLng, z.toDouble())
            val (px2, py2) = latLngToWorldPixel(minLat, maxLng, z.toDouble())
            val dx = kotlin.math.abs(px2 - px1)
            val dy = kotlin.math.abs(py2 - py1)
            if (dx <= w && dy <= h) {
                return (centerLat to centerLng) to z.toFloat()
            }
        }
        return (centerLat to centerLng) to 6f
    }

    fun cacheKey(style: MapTilerStyle, z: Int, x: Int, y: Int): String = "${style.key}_${z}_${x}_${y}"

    fun getCachedBitmap(style: MapTilerStyle, z: Int, x: Int, y: Int): Bitmap? =
        memoryCache.get(cacheKey(style, z, x, y))

    suspend fun fetchTileBitmap(
        context: Context,
        style: MapTilerStyle,
        z: Int,
        x: Int,
        y: Int,
        apiKey: String? = configuredApiKey()
    ): Bitmap? {
        val safeZ = z.coerceIn(0, MAX_ZOOM)
        val n = 1 shl safeZ
        if (y < 0 || y >= n) return null
        val wrappedX = ((x % n) + n) % n
        val key = cacheKey(style, safeZ, wrappedX, y)

        memoryCache.get(key)?.let { return it }

        return withContext(Dispatchers.IO) {
            val cacheDir = File(context.cacheDir, "maptiler/${style.key}/$safeZ").apply { mkdirs() }
            val cacheFile = File(cacheDir, "${wrappedX}_${y}.${style.fileExt}")
            if (cacheFile.exists() && cacheFile.length() > 120L) {
                runCatching {
                    BitmapFactory.decodeFile(cacheFile.absolutePath)
                }.getOrNull()?.let { diskBmp ->
                    memoryCache.put(key, diskBmp)
                    return@withContext diskBmp
                }
            }

            if (apiKey.isNullOrBlank()) return@withContext null

            val url = tileUrl(style, safeZ, wrappedX, y, apiKey)
            val req = Request.Builder()
                .url(url)
                .header("User-Agent", "Pivot-SiteProgress/1.0")
                .build()

            runCatching {
                okHttp.newCall(req).execute().use { resp ->
                    if (!resp.isSuccessful) return@use null
                    val bytes = resp.body?.bytes() ?: return@use null
                    if (bytes.size < 100) return@use null
                    val bmp = BitmapFactory.decodeByteArray(bytes, 0, bytes.size) ?: return@use null
                    runCatching { cacheFile.writeBytes(bytes) }
                    memoryCache.put(key, bmp)
                    bmp
                }
            }.getOrNull()
        }
    }
}
