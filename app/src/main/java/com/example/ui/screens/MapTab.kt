package com.example.ui.screens

import android.Manifest
import android.annotation.SuppressLint
import android.content.Intent
import android.content.pm.PackageManager
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AddRoad
import androidx.compose.material.icons.rounded.Explore
import androidx.compose.material.icons.rounded.FileDownload
import androidx.compose.material.icons.rounded.Fullscreen
import androidx.compose.material.icons.rounded.FullscreenExit
import androidx.compose.material.icons.rounded.Layers
import androidx.compose.material.icons.rounded.MyLocation
import androidx.compose.material.icons.rounded.SatelliteAlt
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FloatingActionButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.SmallFloatingActionButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableDoubleStateOf
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.IntSize
import androidx.compose.ui.unit.dp
import androidx.core.content.ContextCompat
import com.example.domain.model.ChainageEngine
import com.example.domain.model.SectionStatus
import com.example.domain.model.WorkSectionRecord
import com.example.domain.parser.GeoCoordinateConverter
import com.example.domain.parser.KmzAudienceMode
import com.example.domain.parser.SmartFileImporter
import com.example.domain.security.Permissions
import com.example.services.MapTilerStyle
import com.example.services.MapTilerTileEngine
import com.example.ui.components.MapTilerInteractiveView
import com.example.ui.theme.SiteProgressThemeTokens
import com.example.ui.viewmodel.MainUiState
import com.example.ui.viewmodel.MainViewModel
import com.google.android.gms.location.LocationServices
import kotlinx.coroutines.launch
import java.util.Locale

private data class SelectedMapFeature(
    val title: String,
    val subtitle: String,
    val details: String
)

private data class QuickAddDraft(
    val assetCode: String,
    val fromStationM: Long
)

@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@SuppressLint("MissingPermission")
@Composable
fun MapTab(
    state: MainUiState,
    viewModel: MainViewModel,
    isFullscreen: Boolean = false,
    onToggleFullscreen: (Boolean) -> Unit = {},
    onNavigateToSections: () -> Unit = {},
    onCreateProject: () -> Unit
) {
    BackHandler(enabled = isFullscreen) {
        onToggleFullscreen(false)
    }

    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val scheme = MaterialTheme.colorScheme
    val brand = SiteProgressThemeTokens.colors
    val digitPref = state.settings.digitPreference
    val canEdit = Permissions.canEditSections(state.currentRole, viewModel.actorEmail)
    val canManageProjects = Permissions.canManageProjects(state.currentRole, viewModel.actorEmail)

    var mapTilerStyle by remember { mutableStateOf(MapTilerStyle.HYBRID) }
    var camLat by remember { mutableDoubleStateOf(28.1099) }
    var camLng by remember { mutableDoubleStateOf(30.7503) }
    var camZoom by remember { mutableFloatStateOf(7.2f) }
    var viewportSize by remember { mutableStateOf(IntSize(900, 1200)) }
    var deviceLatLng by remember { mutableStateOf<Pair<Double, Double>?>(null) }
    var showKmzDialog by remember { mutableStateOf(false) }
    var selectedFeature by remember { mutableStateOf<SelectedMapFeature?>(null) }
    var quickAddDraft by remember { mutableStateOf<QuickAddDraft?>(null) }

    val locPermLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestMultiplePermissions()
    ) { perms ->
        val granted = perms[Manifest.permission.ACCESS_FINE_LOCATION] == true ||
            perms[Manifest.permission.ACCESS_COARSE_LOCATION] == true
        if (granted) {
            val client = LocationServices.getFusedLocationProviderClient(context)
            client.lastLocation.addOnSuccessListener { loc ->
                if (loc != null) {
                    deviceLatLng = loc.latitude to loc.longitude
                    camLat = loc.latitude
                    camLng = loc.longitude
                    camZoom = 15.5f
                }
            }
        } else {
            viewModel.showToast("يرجى تفعيل صلاحية الموقع لتحديد موقعك على الخريطة")
        }
    }

    if (state.activeProject == null) {
        Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
            Column(
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(12.dp),
                modifier = Modifier.padding(24.dp)
            ) {
                Text(
                    if (canManageProjects) "أنشئ مشروعاً لعرض خريطة MapTiler التفاعلية ومسارات المشروع"
                    else "بانتظار تعيين أو تفعيل المشروع من مالك التطبيق لعرض الخريطة"
                )
                if (canManageProjects) {
                    Button(onClick = onCreateProject) { Text("إنشاء مشروع") }
                }
            }
        }
        return
    }

    val allRoadPolylines = remember(state.assets) {
        state.assets.associate { asset ->
            asset.code to SmartFileImporter.deserializePoints(asset.geometryWgs84Json)
        }.filterValues { it.size >= 2 }
    }

    val allPoints = remember(allRoadPolylines, state.mapOverlays, state.surveyPoints, state.gnssFix, deviceLatLng) {
        val pts = mutableListOf<Pair<Double, Double>>()
        allRoadPolylines.values.flatten().forEach { pts.add(it.lat to it.lng) }
        state.mapOverlays.forEach { ov ->
            ov.outerRing.forEach { pts.add(it.lat to it.lng) }
            if (ov.north != null && ov.south != null && ov.east != null && ov.west != null) {
                pts.add(ov.north to ov.west)
                pts.add(ov.south to ov.east)
            }
        }
        val zone = GeoCoordinateConverter.parseUtmZoneFromEpsg(state.activeProject.crsEpsg)
        state.surveyPoints.forEach { sp ->
            val g = GeoCoordinateConverter.utmToLatLng(sp.eastX, sp.northY, zone)
            pts.add(g.lat to g.lng)
        }
        if (state.gnssFix.isConnected && state.gnssFix.lat != 0.0) pts.add(state.gnssFix.lat to state.gnssFix.lng)
        deviceLatLng?.let { pts.add(it) }
        pts
    }

    val mapTilerKey = remember { MapTilerTileEngine.configuredApiKey() }

    LaunchedEffect(state.activeProject.id, allPoints.size) {
        if (allPoints.isNotEmpty()) {
            val (center, fitZoom) = MapTilerTileEngine.fitCenterAndZoom(
                points = allPoints.take(450),
                viewportWidthPx = viewportSize.width.toFloat(),
                viewportHeightPx = viewportSize.height.toFloat()
            )
            camLat = center.first
            camLng = center.second
            camZoom = fitZoom
        }
    }

    val activeGps = if (state.gnssFix.isConnected && state.gnssFix.lat != 0.0) {
        state.gnssFix.lat to state.gnssFix.lng
    } else {
        deviceLatLng
    }

    Column(modifier = Modifier.fillMaxSize()) {
        // Compact Top Legend & Quick Tools Bar
        Surface(color = brand.topBarContainer, modifier = Modifier.fillMaxWidth()) {
            FlowRow(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 10.dp, vertical = 6.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    LegendDot("فرمة", brand.subgradeBlue, brand.onTopBarContainer)
                    LegendDot("G1", brand.gravel1Amber, brand.onTopBarContainer)
                    LegendDot("G2", brand.gravel2Emerald, brand.onTopBarContainer)
                    LegendDot("أخرى", brand.materialViolet, brand.onTopBarContainer)
                }
                Row(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalAlignment = Alignment.CenterVertically) {
                    OutlinedButton(
                        onClick = {
                            val hasFine = ContextCompat.checkSelfPermission(context, Manifest.permission.ACCESS_FINE_LOCATION) == PackageManager.PERMISSION_GRANTED
                            val hasCoarse = ContextCompat.checkSelfPermission(context, Manifest.permission.ACCESS_COARSE_LOCATION) == PackageManager.PERMISSION_GRANTED
                            if (hasFine || hasCoarse) {
                                LocationServices.getFusedLocationProviderClient(context).lastLocation
                                    .addOnSuccessListener { loc ->
                                        if (loc != null) {
                                            deviceLatLng = loc.latitude to loc.longitude
                                            camLat = loc.latitude
                                            camLng = loc.longitude
                                            camZoom = 15.5f
                                        }
                                    }
                            } else {
                                locPermLauncher.launch(
                                    arrayOf(
                                        Manifest.permission.ACCESS_FINE_LOCATION,
                                        Manifest.permission.ACCESS_COARSE_LOCATION
                                    )
                                )
                            }
                        },
                        border = BorderStroke(1.dp, brand.gold),
                        colors = ButtonDefaults.outlinedButtonColors(contentColor = brand.onTopBarContainer),
                        modifier = Modifier
                            .defaultMinSize(minHeight = 40.dp)
                            .testTag("map_locate_me_button")
                    ) {
                        Icon(Icons.Rounded.MyLocation, contentDescription = "موقعي", modifier = Modifier.size(16.dp))
                        Spacer(Modifier.width(4.dp))
                        Text("GPS")
                    }
                    if (state.modules.kmzExportEnabled) {
                        Button(
                            onClick = { showKmzDialog = true },
                            colors = ButtonDefaults.buttonColors(containerColor = scheme.primary, contentColor = scheme.onPrimary),
                            modifier = Modifier
                                .defaultMinSize(minHeight = 40.dp)
                                .testTag("map_export_kmz_button")
                        ) {
                            Icon(Icons.Rounded.FileDownload, contentDescription = "تصدير KMZ", modifier = Modifier.size(16.dp))
                            Spacer(Modifier.width(4.dp))
                            Text("KMZ")
                        }
                    }
                }
            }
        }

        if (mapTilerKey == null || !state.syncStatus.isOnline) {
            Surface(
                color = brand.syncAmber.copy(alpha = 0.16f),
                border = BorderStroke(1.dp, brand.syncAmber),
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("map_fallback_banner")
            ) {
                Text(
                    text = if (mapTilerKey == null) {
                        "أضف MAPTILER_API_KEY في لوحة Secrets لتفعيل صور القمر الصناعي والشوارع الحية."
                    } else {
                        "وضع أوفلاين — يتم عرض المقاطع المحفوظة وخرائط MapTiler المخزنة مؤقتاً."
                    },
                    style = MaterialTheme.typography.bodySmall,
                    color = scheme.onSurface,
                    fontWeight = FontWeight.SemiBold,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp)
                )
            }
        }

        Box(
            modifier = Modifier
                .weight(1f)
                .fillMaxWidth()
        ) {
            MapTilerInteractiveView(
                centerLat = camLat,
                centerLng = camLng,
                zoom = camZoom,
                style = mapTilerStyle,
                apiKey = mapTilerKey,
                roadPolylines = allRoadPolylines,
                sections = state.sections,
                overlays = state.mapOverlays,
                surveyPoints = state.surveyPoints,
                crsEpsg = state.activeProject.crsEpsg,
                activeGpsLatLng = activeGps,
                canEdit = canEdit,
                brand = brand,
                onCameraChange = { lat, lng, z ->
                    camLat = lat
                    camLng = lng
                    camZoom = z
                },
                onViewportMeasured = { viewportSize = it },
                onTapCoordinate = { lat, lng ->
                    val nearest = GeoCoordinateConverter.nearestChainageOnPolylines(lat, lng, allRoadPolylines)
                    if (nearest != null) {
                        val (code, stationM) = nearest
                        val matchingSec = state.sections.firstOrNull {
                            it.assetCode == code && stationM in it.fromM..it.toM
                        }
                        selectedFeature = if (matchingSec != null) {
                            sectionFeature(matchingSec, state, digitPref)
                        } else {
                            SelectedMapFeature(
                                title = "طريق $code",
                                subtitle = "المحطة: ${ChainageEngine.formatMetersToChainage(stationM, digitPref)}",
                                details = if (canEdit) {
                                    "انقر \"فتح التفاصيل\" لعرض القطاعات أو الضغط المطول لإضافة قطاع عند هذه المحطة."
                                } else {
                                    "انقر \"فتح التفاصيل\" لعرض قطاعات شركتك على هذا الطريق."
                                }
                            )
                        }
                    } else if (state.mapOverlays.isNotEmpty()) {
                        val ov = state.mapOverlays.first()
                        selectedFeature = SelectedMapFeature(
                            title = ov.name,
                            subtitle = "طبقة KMZ (${ov.geometryType})",
                            details = ov.description ?: "معرف: ${ov.placemarkId}"
                        )
                    }
                },
                onLongPressCoordinate = { lat, lng ->
                    if (!canEdit) return@MapTilerInteractiveView
                    val nearest = GeoCoordinateConverter.nearestChainageOnPolylines(lat, lng, allRoadPolylines)
                    quickAddDraft = QuickAddDraft(
                        assetCode = nearest?.first ?: state.assets.firstOrNull()?.code ?: "SR1",
                        fromStationM = nearest?.second ?: 0L
                    )
                },
                sectionColorProvider = { workItemKey -> workItemColor(workItemKey, brand) },
                modifier = Modifier.fillMaxSize()
            )

            if (allPoints.isEmpty()) {
                Surface(
                    color = scheme.surface.copy(alpha = 0.92f),
                    border = BorderStroke(1.dp, scheme.outline),
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier
                        .align(Alignment.TopStart)
                        .padding(12.dp)
                ) {
                    Text(
                        "لم تُربط إحداثيات مسارات بعد — خريطة MapTiler جاهزة للاستعراض.",
                        color = scheme.onSurface,
                        style = MaterialTheme.typography.bodySmall,
                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp)
                    )
                }
            }

            // Floating Map Controls: MapTiler Style Switcher, Compass Reset, Fullscreen Toggle, Quick Add
            Column(
                modifier = Modifier
                    .align(Alignment.TopEnd)
                    .padding(12.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp),
                horizontalAlignment = Alignment.End
            ) {
                SmallFloatingActionButton(
                    onClick = {
                        mapTilerStyle = mapTilerStyle.next()
                        viewModel.showToast("طبقة الخريطة: ${mapTilerStyle.labelAr}")
                    },
                    shape = CircleShape,
                    containerColor = scheme.surface,
                    contentColor = scheme.onSurface,
                    elevation = FloatingActionButtonDefaults.elevation(4.dp),
                    modifier = Modifier.testTag("map_layer_toggle_button")
                ) {
                    Icon(Icons.Rounded.Layers, contentDescription = "تبديل قمر صناعي / شوارع")
                }
                SmallFloatingActionButton(
                    onClick = {
                        if (allPoints.isNotEmpty()) {
                            val (center, fitZoom) = MapTilerTileEngine.fitCenterAndZoom(
                                points = allPoints.take(450),
                                viewportWidthPx = viewportSize.width.toFloat(),
                                viewportHeightPx = viewportSize.height.toFloat()
                            )
                            camLat = center.first
                            camLng = center.second
                            camZoom = fitZoom
                        } else {
                            camLat = 28.1099
                            camLng = 30.7503
                            camZoom = 7.2f
                        }
                    },
                    shape = CircleShape,
                    containerColor = scheme.surface,
                    contentColor = brand.gold,
                    elevation = FloatingActionButtonDefaults.elevation(4.dp),
                    modifier = Modifier.testTag("map_compass_button")
                ) {
                    Icon(Icons.Rounded.Explore, contentDescription = "تركيز الخريطة على المشروع")
                }
                SmallFloatingActionButton(
                    onClick = { onToggleFullscreen(!isFullscreen) },
                    shape = CircleShape,
                    containerColor = scheme.surface,
                    contentColor = scheme.onSurface,
                    elevation = FloatingActionButtonDefaults.elevation(4.dp),
                    modifier = Modifier.testTag("map_fullscreen_button")
                ) {
                    Icon(
                        imageVector = if (isFullscreen) Icons.Rounded.FullscreenExit else Icons.Rounded.Fullscreen,
                        contentDescription = if (isFullscreen) "إنهاء ملء الشاشة" else "ملء الشاشة"
                    )
                }
                if (canEdit) {
                    SmallFloatingActionButton(
                        onClick = {
                            quickAddDraft = QuickAddDraft(
                                assetCode = state.assets.firstOrNull()?.code ?: "SR1",
                                fromStationM = 0L
                            )
                        },
                        shape = CircleShape,
                        containerColor = scheme.primary,
                        contentColor = scheme.onPrimary,
                        elevation = FloatingActionButtonDefaults.elevation(4.dp),
                        modifier = Modifier.testTag("map_quick_add_section_button")
                    ) {
                        Icon(Icons.Rounded.AddRoad, contentDescription = "إضافة قطاع هنا")
                    }
                }
            }

            if (state.gnssFix.isConnected || state.gnssFix.isSimulationMode) {
                Surface(
                    color = scheme.surface.copy(alpha = 0.95f),
                    border = BorderStroke(1.dp, brand.gold),
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier
                        .align(Alignment.BottomCenter)
                        .fillMaxWidth()
                        .padding(start = 12.dp, end = 64.dp, bottom = 46.dp)
                ) {
                    Row(
                        modifier = Modifier.padding(10.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Icon(Icons.Rounded.SatelliteAlt, contentDescription = null, tint = brand.gold)
                        Column {
                            Text(
                                text = state.gnssFix.connectedDeviceName + " (${state.gnssFix.fixQualityLabel})",
                                fontWeight = FontWeight.Bold,
                                color = scheme.onSurface,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                            val ch = state.gnssFix.matchedChainageM?.let {
                                "${state.gnssFix.matchedAssetCode} • ${ChainageEngine.formatMetersToChainage(it, digitPref)}"
                            } ?: "خارج نطاق المحطات المسجلة"
                            Text(
                                text = "E=${"%.1f".format(Locale.US, state.gnssFix.easting)}  N=${"%.1f".format(Locale.US, state.gnssFix.northing)}  |  $ch",
                                color = scheme.onSurfaceVariant,
                                style = MaterialTheme.typography.bodySmall,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                    }
                }
            }
        }
    }

    selectedFeature?.let { feat ->
        ModalBottomSheet(onDismissRequest = { selectedFeature = null }) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 20.dp, vertical = 12.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Text(feat.title, style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.Bold)
                Text(feat.subtitle, style = MaterialTheme.typography.titleSmall, color = scheme.primary)
                Text(feat.details, style = MaterialTheme.typography.bodyMedium, color = scheme.onSurfaceVariant)
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                    Button(
                        onClick = {
                            selectedFeature = null
                            onNavigateToSections()
                        },
                        modifier = Modifier.weight(1f).testTag("map_feature_open_details_button")
                    ) {
                        Text("فتح التفاصيل")
                    }
                    OutlinedButton(
                        onClick = { selectedFeature = null },
                        modifier = Modifier.weight(1f)
                    ) {
                        Text("إغلاق")
                    }
                }
                Spacer(Modifier.height(14.dp))
            }
        }
    }

    quickAddDraft?.let { draft ->
        var roadCode by remember(draft) { mutableStateOf(draft.assetCode) }
        var companyName by remember(draft) { mutableStateOf(state.companies.firstOrNull()?.canonicalName ?: "عام") }
        var workItemKey by remember(draft) { mutableStateOf(state.workItems.firstOrNull()?.key ?: "form") }
        var fromStr by remember(draft) { mutableStateOf(draft.fromStationM.toString()) }
        var toStr by remember(draft) { mutableStateOf((draft.fromStationM + 100L).toString()) }
        var note by remember(draft) { mutableStateOf("أُضيف من الخريطة") }

        AlertDialog(
            onDismissRequest = { quickAddDraft = null },
            title = { Text("إضافة قطاع هنا", fontWeight = FontWeight.Bold) },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(
                        value = roadCode,
                        onValueChange = { roadCode = it },
                        label = { Text("كود الطريق / المحور") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )
                    OutlinedTextField(
                        value = companyName,
                        onValueChange = { companyName = it },
                        label = { Text("الشركة المنفذة") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )
                    FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        state.workItems.take(4).forEach { wi ->
                            OutlinedButton(
                                onClick = { workItemKey = wi.key },
                                border = BorderStroke(1.dp, if (workItemKey == wi.key) brand.gold else scheme.outline)
                            ) {
                                Text(wi.labelAr.substringBefore(" ("))
                            }
                        }
                    }
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        OutlinedTextField(
                            value = fromStr,
                            onValueChange = { fromStr = it },
                            label = { Text("من محطة (م)") },
                            singleLine = true,
                            modifier = Modifier.weight(1f)
                        )
                        OutlinedTextField(
                            value = toStr,
                            onValueChange = { toStr = it },
                            label = { Text("إلى محطة (م)") },
                            singleLine = true,
                            modifier = Modifier.weight(1f)
                        )
                    }
                    OutlinedTextField(
                        value = note,
                        onValueChange = { note = it },
                        label = { Text("ملاحظة") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )
                }
            },
            confirmButton = {
                Button(
                    onClick = {
                        viewModel.addOrUpdateSection(
                            assetCode = roadCode,
                            companyName = companyName,
                            workItemKey = workItemKey,
                            fromStr = fromStr,
                            toStr = toStr,
                            status = SectionStatus.DONE,
                            note = note
                        )
                        quickAddDraft = null
                    },
                    modifier = Modifier.testTag("map_confirm_add_section_button")
                ) { Text("حفظ القطاع") }
            },
            dismissButton = {
                TextButton(onClick = { quickAddDraft = null }) { Text("إلغاء") }
            }
        )
    }

    if (showKmzDialog) {
        val isContractor = Permissions.isContractorScoped(state.currentRole, viewModel.actorEmail)
        var audience by remember {
            mutableStateOf(if (isContractor) KmzAudienceMode.SINGLE_COMPANY else KmzAudienceMode.OFFICE_FULL)
        }
        var selectedCompany by remember {
            mutableStateOf(
                Permissions.resolveScopedCompanyName(state.companies, state.scopedCompanyId)
                    ?: state.companies.firstOrNull()?.canonicalName.orEmpty()
            )
        }

        AlertDialog(
            onDismissRequest = { showKmzDialog = false },
            title = { Text("تصدير ملف KMZ (Google Earth)", fontWeight = FontWeight.Bold) },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text("اختر مستوى التصدير والمجلدات:")
                    val availableModes = if (isContractor) listOf(KmzAudienceMode.SINGLE_COMPANY) else KmzAudienceMode.entries
                    availableModes.forEach { mode ->
                        val active = audience == mode
                        OutlinedButton(
                            onClick = { audience = mode },
                            border = BorderStroke(1.dp, if (active) brand.gold else scheme.outline),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Text(mode.arabicLabel, fontWeight = if (active) FontWeight.Bold else FontWeight.Normal)
                        }
                    }
                    if (audience == KmzAudienceMode.SINGLE_COMPANY && state.companies.isNotEmpty() && !isContractor) {
                        Text("اختر الشركة:")
                        state.companies.take(5).forEach { co ->
                            TextButton(onClick = { selectedCompany = co.canonicalName }) {
                                Text(if (selectedCompany == co.canonicalName) "✓ ${co.canonicalName}" else co.canonicalName)
                            }
                        }
                    }
                }
            },
            confirmButton = {
                Button(
                    onClick = {
                        showKmzDialog = false
                        scope.launch {
                            val uri = viewModel.exportKmzFileUri(context, audience, selectedCompany)
                            if (uri != null) {
                                val share = Intent(Intent.ACTION_SEND).apply {
                                    type = "application/vnd.google-earth.kmz"
                                    putExtra(Intent.EXTRA_STREAM, uri)
                                    addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
                                }
                                context.startActivity(Intent.createChooser(share, "مشاركة ملف KMZ"))
                            }
                        }
                    }
                ) { Text("توليد ومشاركة KMZ") }
            },
            dismissButton = {
                TextButton(onClick = { showKmzDialog = false }) { Text("إلغاء") }
            }
        )
    }
}

private fun sectionFeature(
    sec: WorkSectionRecord,
    state: MainUiState,
    digitPref: com.example.domain.model.DigitPreference
): SelectedMapFeature {
    val itemLabel = state.workItems.firstOrNull { it.key == sec.workItemKey }?.labelAr ?: sec.workItemKey
    val rangeStr = "${ChainageEngine.formatMetersToChainage(sec.fromM, digitPref)} → ${ChainageEngine.formatMetersToChainage(sec.toM, digitPref)}"
    return SelectedMapFeature(
        title = "${sec.assetCode} • $itemLabel",
        subtitle = "الشركة: ${sec.companyName} (${SectionStatus.fromKey(sec.status).arabicLabel})",
        details = "المحطات: $rangeStr • التاريخ: ${sec.workDate}" + (sec.note?.let { "\nملاحظة: $it" } ?: "")
    )
}

private fun workItemColor(workItemKey: String, brand: com.example.ui.theme.BrandColors): Color =
    when (workItemKey) {
        "form" -> brand.subgradeBlue
        "g1" -> brand.gravel1Amber
        "g2" -> brand.gravel2Emerald
        else -> brand.materialViolet
    }

@Composable
private fun LegendDot(label: String, color: Color, textColor: Color) {
    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(4.dp)) {
        Box(modifier = Modifier.size(10.dp).background(color, RoundedCornerShape(3.dp)))
        Text(label, color = textColor, style = MaterialTheme.typography.bodySmall)
    }
}
