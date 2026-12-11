package com.example.ui.components

import android.graphics.Bitmap
import android.graphics.BitmapFactory
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.gestures.detectTransformGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.Remove
import androidx.compose.material3.FloatingActionButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.SmallFloatingActionButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateMapOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.PathFillType
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.IntSize
import androidx.compose.ui.unit.dp
import com.example.domain.model.GeoPoint
import com.example.domain.model.MapOverlayRecord
import com.example.domain.model.SurveyPointRecord
import com.example.domain.model.WorkSectionRecord
import com.example.domain.parser.GeoCoordinateConverter
import com.example.domain.parser.RichKmzOverlayParser
import com.example.services.MapTilerStyle
import com.example.services.MapTilerTileEngine
import com.example.ui.theme.BrandColors
import kotlinx.coroutines.async
import kotlinx.coroutines.awaitAll
import kotlinx.coroutines.coroutineScope
import kotlin.math.ceil
import kotlin.math.floor
import kotlin.math.pow
import kotlin.math.roundToInt

@Composable
fun MapTilerInteractiveView(
    centerLat: Double,
    centerLng: Double,
    zoom: Float,
    style: MapTilerStyle,
    apiKey: String?,
    roadPolylines: Map<String, List<GeoPoint>>,
    sections: List<WorkSectionRecord>,
    overlays: List<MapOverlayRecord>,
    surveyPoints: List<SurveyPointRecord>,
    crsEpsg: String,
    activeGpsLatLng: Pair<Double, Double>?,
    canEdit: Boolean,
    brand: BrandColors,
    onCameraChange: (lat: Double, lng: Double, zoom: Float) -> Unit,
    onTapCoordinate: (lat: Double, lng: Double) -> Unit,
    onLongPressCoordinate: (lat: Double, lng: Double) -> Unit,
    onViewportMeasured: (IntSize) -> Unit = {},
    sectionColorProvider: (String) -> Color,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val scheme = MaterialTheme.colorScheme
    var viewportSize by remember { mutableStateOf(IntSize.Zero) }
    val loadedTiles = remember { mutableStateMapOf<String, Bitmap>() }
    var tileTick by remember { mutableIntStateOf(0) }

    val tileZ = zoom.roundToInt().coerceIn(MapTilerTileEngine.MIN_ZOOM, MapTilerTileEngine.MAX_ZOOM)
    val scale = 2.0.pow((zoom - tileZ).toDouble()).toFloat()
    val (centerWx, centerWy) = remember(centerLat, centerLng, tileZ) {
        MapTilerTileEngine.latLngToWorldPixel(centerLat, centerLng, tileZ.toDouble())
    }

    val tileRange = remember(viewportSize, centerWx, centerWy, tileZ, scale) {
        if (viewportSize.width <= 0 || viewportSize.height <= 0) {
            null
        } else {
            val halfW = (viewportSize.width / 2f) / scale
            val halfH = (viewportSize.height / 2f) / scale
            val maxTile = (1 shl tileZ) - 1
            val minTx = floor((centerWx - halfW) / MapTilerTileEngine.TILE_SIZE_PX).toInt()
            val maxTx = floor((centerWx + halfW) / MapTilerTileEngine.TILE_SIZE_PX).toInt()
            val minTy = floor((centerWy - halfH) / MapTilerTileEngine.TILE_SIZE_PX).toInt().coerceIn(0, maxTile)
            val maxTy = floor((centerWy + halfH) / MapTilerTileEngine.TILE_SIZE_PX).toInt().coerceIn(0, maxTile)
            listOf(minTx, maxTx, minTy, maxTy)
        }
    }

    LaunchedEffect(style, tileZ, tileRange, apiKey) {
        val range = tileRange ?: return@LaunchedEffect
        val (minTx, maxTx, minTy, maxTy) = range
        val coords = buildList {
            for (ty in minTy..maxTy) {
                for (tx in minTx..maxTx) {
                    val key = MapTilerTileEngine.cacheKey(style, tileZ, ((tx % (1 shl tileZ)) + (1 shl tileZ)) % (1 shl tileZ), ty)
                    if (!loadedTiles.containsKey(key)) add(tx to ty)
                }
            }
        }.take(28)

        if (coords.isNotEmpty()) {
            coroutineScope {
                coords.map { (tx, ty) ->
                    async {
                        val bmp = MapTilerTileEngine.fetchTileBitmap(context, style, tileZ, tx, ty, apiKey)
                        if (bmp != null) {
                            val n = 1 shl tileZ
                            val wx = ((tx % n) + n) % n
                            val k = MapTilerTileEngine.cacheKey(style, tileZ, wx, ty)
                            loadedTiles[k] = bmp
                        }
                    }
                }.awaitAll()
                tileTick++
            }
        }
    }

    val groundBitmaps = remember(overlays) {
        overlays.filter { it.geometryType == "ground_overlay" && !it.groundImagePath.isNullOrBlank() }
            .mapNotNull { ov ->
                val bmp = runCatching { BitmapFactory.decodeFile(ov.groundImagePath) }.getOrNull()
                if (bmp != null) ov.id to bmp else null
            }
            .toMap()
    }

    Box(
        modifier = modifier
            .fillMaxSize()
            .background(if (style == MapTilerStyle.HYBRID) Color(0xFF0F172A) else brand.mapCanvasBg)
            .onSizeChanged { newSize ->
                viewportSize = newSize
                onViewportMeasured(newSize)
            }
            .testTag("maptiler_interactive_view")
            .pointerInput(centerLat, centerLng, zoom) {
                detectTransformGestures { _, pan, gestureZoom, _ ->
                    val newZoom = (zoom + kotlin.math.ln(gestureZoom.toDouble()).toFloat() / kotlin.math.ln(2.0).toFloat())
                        .coerceIn(MapTilerTileEngine.MIN_ZOOM.toFloat(), MapTilerTileEngine.MAX_ZOOM.toFloat())
                    val (curWx, curWy) = MapTilerTileEngine.latLngToWorldPixel(centerLat, centerLng, zoom.toDouble())
                    val nextWx = curWx - pan.x.toDouble()
                    val nextWy = curWy - pan.y.toDouble()
                    val (nextLat, nextLng) = MapTilerTileEngine.worldPixelToLatLng(nextWx, nextWy, zoom.toDouble())
                    onCameraChange(nextLat, nextLng, newZoom)
                }
            }
            .pointerInput(centerLat, centerLng, zoom, viewportSize, canEdit) {
                detectTapGestures(
                    onTap = { tap ->
                        if (viewportSize.width <= 0 || viewportSize.height <= 0) return@detectTapGestures
                        val (curWx, curWy) = MapTilerTileEngine.latLngToWorldPixel(centerLat, centerLng, zoom.toDouble())
                        val tapWx = curWx + (tap.x - viewportSize.width / 2f)
                        val tapWy = curWy + (tap.y - viewportSize.height / 2f)
                        val (lat, lng) = MapTilerTileEngine.worldPixelToLatLng(tapWx, tapWy, zoom.toDouble())
                        onTapCoordinate(lat, lng)
                    },
                    onDoubleTap = { tap ->
                        if (viewportSize.width <= 0 || viewportSize.height <= 0) return@detectTapGestures
                        val (curWx, curWy) = MapTilerTileEngine.latLngToWorldPixel(centerLat, centerLng, zoom.toDouble())
                        val tapWx = curWx + (tap.x - viewportSize.width / 2f)
                        val tapWy = curWy + (tap.y - viewportSize.height / 2f)
                        val (lat, lng) = MapTilerTileEngine.worldPixelToLatLng(tapWx, tapWy, zoom.toDouble())
                        val nextZoom = (zoom + 1f).coerceAtMost(MapTilerTileEngine.MAX_ZOOM.toFloat())
                        onCameraChange(lat, lng, nextZoom)
                    },
                    onLongPress = { press ->
                        if (!canEdit || viewportSize.width <= 0 || viewportSize.height <= 0) return@detectTapGestures
                        val (curWx, curWy) = MapTilerTileEngine.latLngToWorldPixel(centerLat, centerLng, zoom.toDouble())
                        val pressWx = curWx + (press.x - viewportSize.width / 2f)
                        val pressWy = curWy + (press.y - viewportSize.height / 2f)
                        val (lat, lng) = MapTilerTileEngine.worldPixelToLatLng(pressWx, pressWy, zoom.toDouble())
                        onLongPressCoordinate(lat, lng)
                    }
                )
            }
    ) {
        Canvas(modifier = Modifier.fillMaxSize()) {
            @Suppress("UNUSED_EXPRESSION")
            tileTick
            val w = size.width
            val h = size.height
            val nTiles = 1 shl tileZ

            fun project(lat: Double, lng: Double): Offset {
                val (wx, wy) = MapTilerTileEngine.latLngToWorldPixel(lat, lng, tileZ.toDouble())
                return Offset(
                    x = ((wx - centerWx) * scale + w / 2f).toFloat(),
                    y = ((wy - centerWy) * scale + h / 2f).toFloat()
                )
            }

            // 1. Subtle backing grid while tiles stream
            val gridStep = 80f
            var gx = 0f
            while (gx < w) {
                drawLine(brand.mapGridLine.copy(alpha = 0.35f), Offset(gx, 0f), Offset(gx, h), 1f)
                gx += gridStep
            }
            var gy = 0f
            while (gy < h) {
                drawLine(brand.mapGridLine.copy(alpha = 0.35f), Offset(0f, gy), Offset(w, gy), 1f)
                gy += gridStep
            }

            // 2. MapTiler Raster Base Tiles
            val range = tileRange
            if (range != null) {
                val (minTx, maxTx, minTy, maxTy) = range
                val scaledTilePx = MapTilerTileEngine.TILE_SIZE_PX * scale
                for (ty in minTy..maxTy) {
                    for (tx in minTx..maxTx) {
                        val wrappedX = ((tx % nTiles) + nTiles) % nTiles
                        val key = MapTilerTileEngine.cacheKey(style, tileZ, wrappedX, ty)
                        val bmp = loadedTiles[key] ?: MapTilerTileEngine.getCachedBitmap(style, tileZ, wrappedX, ty)
                        if (bmp != null) {
                            val left = ((tx * MapTilerTileEngine.TILE_SIZE_PX.toDouble() - centerWx) * scale + w / 2f).toFloat()
                            val top = ((ty * MapTilerTileEngine.TILE_SIZE_PX.toDouble() - centerWy) * scale + h / 2f).toFloat()
                            val right = left + scaledTilePx
                            val bottom = top + scaledTilePx
                            drawImage(
                                image = bmp.asImageBitmap(),
                                dstOffset = IntOffset(floor(left).toInt(), floor(top).toInt()),
                                dstSize = IntSize(
                                    (ceil(right).toInt() - floor(left).toInt()).coerceAtLeast(1),
                                    (ceil(bottom).toInt() - floor(top).toInt()).coerceAtLeast(1)
                                )
                            )
                        }
                    }
                }
            }

            // 3. KMZ Ground Overlays
            overlays.filter { it.geometryType == "ground_overlay" }.forEach { ov ->
                val bmp = groundBitmaps[ov.id]
                val n = ov.north
                val s = ov.south
                val e = ov.east
                val west = ov.west
                if (bmp != null && n != null && s != null && e != null && west != null) {
                    val topLeft = project(n, west)
                    val bottomRight = project(s, e)
                    val drawW = (bottomRight.x - topLeft.x).roundToInt().coerceAtLeast(1)
                    val drawH = (bottomRight.y - topLeft.y).roundToInt().coerceAtLeast(1)
                    drawImage(
                        image = bmp.asImageBitmap(),
                        dstOffset = IntOffset(topLeft.x.roundToInt(), topLeft.y.roundToInt()),
                        dstSize = IntSize(drawW, drawH),
                        alpha = 0.85f
                    )
                }
            }

            // 4. KMZ Polygons, Polylines, Points
            overlays.forEach { ov ->
                when (ov.geometryType) {
                    "polygon" -> {
                        val outer = RichKmzOverlayParser.simplifyForZoom(ov.outerRing, zoom, isClosedPolygon = true)
                        if (outer.size >= 3) {
                            val path = Path().apply {
                                fillType = PathFillType.EvenOdd
                                outer.forEachIndexed { idx, p ->
                                    val o = project(p.lat, p.lng)
                                    if (idx == 0) moveTo(o.x, o.y) else lineTo(o.x, o.y)
                                }
                                close()
                                ov.holes.forEach { hole ->
                                    val sHole = RichKmzOverlayParser.simplifyForZoom(hole, zoom, isClosedPolygon = true)
                                    if (sHole.size >= 3) {
                                        sHole.forEachIndexed { idx, p ->
                                            val o = project(p.lat, p.lng)
                                            if (idx == 0) moveTo(o.x, o.y) else lineTo(o.x, o.y)
                                        }
                                        close()
                                    }
                                }
                            }
                            drawPath(path, color = Color(ov.fillColorArgb.toInt()))
                            drawPath(path, color = Color(ov.strokeColorArgb.toInt()), style = Stroke(width = ov.strokeWidthPx.coerceIn(2f, 10f)))
                        }
                    }
                    "polyline" -> {
                        val pts = RichKmzOverlayParser.simplifyForZoom(ov.outerRing, zoom)
                        if (pts.size >= 2) {
                            val path = Path().apply {
                                pts.forEachIndexed { idx, p ->
                                    val o = project(p.lat, p.lng)
                                    if (idx == 0) moveTo(o.x, o.y) else lineTo(o.x, o.y)
                                }
                            }
                            drawPath(path, color = Color(ov.strokeColorArgb.toInt()), style = Stroke(width = ov.strokeWidthPx.coerceIn(2f, 12f), cap = StrokeCap.Round))
                        }
                    }
                    "point" -> {
                        ov.outerRing.firstOrNull()?.let { p ->
                            drawCircle(Color(ov.strokeColorArgb.toInt()), radius = 8f, center = project(p.lat, p.lng))
                        }
                    }
                }
            }

            // 5. Road Centerlines
            for ((_, pts) in roadPolylines) {
                val simp = RichKmzOverlayParser.simplifyForZoom(pts, zoom)
                if (simp.size < 2) continue
                val path = Path().apply {
                    simp.forEachIndexed { idx, p ->
                        val o = project(p.lat, p.lng)
                        if (idx == 0) moveTo(o.x, o.y) else lineTo(o.x, o.y)
                    }
                }
                drawPath(path, color = brand.mapBaseStroke, style = Stroke(width = 6f, cap = StrokeCap.Round))
            }

            // 6. Color-Coded Executed Work Sections
            for (sec in sections) {
                val roadPts = roadPolylines[sec.assetCode] ?: continue
                val sliced = GeoCoordinateConverter.slicePolylineByMeters(roadPts, sec.fromM, sec.toM)
                if (sliced.size < 2) continue
                val col = sectionColorProvider(sec.workItemKey)
                val path = Path().apply {
                    sliced.forEachIndexed { idx, p ->
                        val o = project(p.lat, p.lng)
                        if (idx == 0) moveTo(o.x, o.y) else lineTo(o.x, o.y)
                    }
                }
                drawPath(path, color = col, style = Stroke(width = 11f, cap = StrokeCap.Round))
            }

            // 7. Survey Points
            val zone = GeoCoordinateConverter.parseUtmZoneFromEpsg(crsEpsg)
            surveyPoints.take(250).forEach { sp ->
                val g = GeoCoordinateConverter.utmToLatLng(sp.eastX, sp.northY, zone)
                val o = project(g.lat, g.lng)
                drawCircle(brand.pureWhite, radius = 7f, center = o)
                drawCircle(brand.gold, radius = 5f, center = o)
            }

            // 8. Live GPS / GNSS Marker
            activeGpsLatLng?.let { (lat, lng) ->
                val c = project(lat, lng)
                drawCircle(brand.gpsSkyBlue.copy(alpha = 0.28f), radius = 26f, center = c)
                drawCircle(brand.gpsSkyBlue, radius = 10f, center = c)
                drawCircle(brand.pureWhite, radius = 4.5f, center = c)
            }
        }

        // Zoom +/- Controls (Bottom End)
        Column(
            modifier = Modifier
                .align(Alignment.BottomEnd)
                .padding(end = 12.dp, bottom = 18.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            SmallFloatingActionButton(
                onClick = {
                    onCameraChange(
                        centerLat,
                        centerLng,
                        (zoom + 1f).coerceAtMost(MapTilerTileEngine.MAX_ZOOM.toFloat())
                    )
                },
                containerColor = scheme.surface,
                contentColor = scheme.onSurface,
                elevation = FloatingActionButtonDefaults.elevation(4.dp),
                modifier = Modifier.testTag("map_zoom_in_button")
            ) {
                Icon(Icons.Rounded.Add, contentDescription = "تكبير الخريطة")
            }
            SmallFloatingActionButton(
                onClick = {
                    onCameraChange(
                        centerLat,
                        centerLng,
                        (zoom - 1f).coerceAtLeast(MapTilerTileEngine.MIN_ZOOM.toFloat())
                    )
                },
                containerColor = scheme.surface,
                contentColor = scheme.onSurface,
                elevation = FloatingActionButtonDefaults.elevation(4.dp),
                modifier = Modifier.testTag("map_zoom_out_button")
            ) {
                Icon(Icons.Rounded.Remove, contentDescription = "تصغير الخريطة")
            }
        }

        // Attribution + Active Style Chip (Bottom Start)
        Surface(
            color = scheme.surface.copy(alpha = 0.88f),
            border = BorderStroke(1.dp, scheme.outline.copy(alpha = 0.4f)),
            shape = RoundedCornerShape(8.dp),
            modifier = Modifier
                .align(Alignment.BottomStart)
                .padding(start = 10.dp, bottom = 10.dp)
        ) {
            Text(
                text = "${style.labelAr} • MapTiler",
                style = MaterialTheme.typography.labelSmall,
                fontWeight = FontWeight.SemiBold,
                color = scheme.onSurface,
                modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
            )
        }
    }
}
