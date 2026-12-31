package com.byravim.roam.ui

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.AnimationState
import androidx.compose.animation.core.VectorConverter
import androidx.compose.animation.core.animate
import androidx.compose.animation.core.animateDecay
import androidx.compose.animation.core.exponentialDecay
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.gestures.detectTransformGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.MutableState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.saveable.listSaver
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.input.pointer.PointerEventPass
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.input.pointer.util.VelocityTracker
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalInspectionMode
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.viewinterop.AndroidView
import com.byravim.roam.data.Country
import com.byravim.roam.data.Travels
import com.byravim.roam.data.badge
import com.byravim.roam.data.nextPlan
import java.time.LocalDate
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

val CameraSaver = listSaver<Camera, Float>(save = { listOf(it.lon, it.lat, it.scale) }, restore = { Camera(it[0], it[1], it[2]) })

val HomeCamera = Camera(20f, 30f, 1f)

@Composable
fun GlobeScreen(
    travels: Travels,
    countries: Map<String, Country>,
    today: LocalDate,
    camera: MutableState<Camera>,
    onCountry: (String) -> Unit,
    onSearch: () -> Unit,
    onBackup: () -> Unit,
    onPlan: (String) -> Unit,
    onAddPlan: () -> Unit,
) {
    val zoomed = camera.value.scale > 1.12f
    Box(Modifier.fillMaxSize()) {
        SecurityPattern(Pattern.Halo, Modifier.fillMaxSize(), .5f)
        GlobeMap(travels, countries, camera, onCountry, Modifier.fillMaxSize())
        Column(
            Modifier.align(Alignment.TopCenter).statusBarsPadding().widthIn(max = MaxWidth).fillMaxWidth()
                .padding(start = 16.dp, end = 16.dp, top = 14.dp),
        ) {
            Row(horizontalArrangement = Arrangement.spacedBy(10.dp), verticalAlignment = Alignment.Top) {
                val backing by animateColorAsState(if (zoomed) Color.White.copy(alpha = .9f) else Color.White.copy(alpha = 0f), label = "backing")
                Column(
                    Modifier.background(backing, RoundedCornerShape(14.dp)).padding(horizontal = 6.dp, vertical = 4.dp)
                        .semantics(mergeDescendants = true) { },
                ) {
                    Text("${travels.visited.size}", style = Title.copy(fontSize = 60.sp, lineHeight = 58.sp))
                    Text("of ${countries.size} countries", style = Small)
                }
                Box(Modifier.weight(1f))
                RoundButton(Icons.Backup, "Backup and import", onBackup)
                RoundButton(Icons.Search, "Search countries", onSearch)
            }
        }
        Column(
            Modifier.align(Alignment.BottomCenter).widthIn(max = MaxWidth).fillMaxWidth().padding(horizontal = 16.dp).padding(bottom = 16.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            AnimatedVisibility(!zoomed, enter = fadeIn(), exit = fadeOut()) { Key() }
            NextTrip(travels, countries, today, onPlan, onAddPlan)
        }
    }
}

@Composable
private fun Key() {
    Row(horizontalArrangement = Arrangement.spacedBy(24.dp), verticalAlignment = Alignment.CenterVertically) {
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
            Canvas(Modifier.size(24.dp, 16.dp)) { drawRoundRect(Pass.Ink, cornerRadius = CornerRadius(3.dp.toPx())) }
            Text("Visited", style = Small.copy(color = Pass.Ink))
        }
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
            Canvas(Modifier.size(24.dp)) {
                val d = 1.dp.toPx()
                drawCircle(Color.White, 10.8f * d)
                drawCircle(Pass.Red, 10.8f * d, style = Stroke(1.6f * d, pathEffect = PathEffect.dashPathEffect(floatArrayOf(4 * d, 2.8f * d))))
                for ((a, b) in listOf(Offset(6.5f, 14f) to Offset(14f, 6.5f), Offset(10f, 17.5f) to Offset(17.5f, 10f))) {
                    drawLine(Pass.Red, a * d, b * d, 1.7f * d)
                }
            }
            Text("Planned", style = Small.copy(color = Pass.Ink))
        }
    }
}

/** A visa with room for the stamp. */
@Composable
fun Visa(modifier: Modifier = Modifier, onClick: () -> Unit, content: @Composable () -> Unit) {
    val shape = RoundedCornerShape(10.dp)
    Box(modifier.fillMaxWidth().clip(shape).background(VisaPaper).border(1.2.dp, Pass.Edge, shape).clickable(role = Role.Button, onClick = onClick)) {
        SecurityPattern(Pattern.Visa, Modifier.matchParentSize(), .38f)
        content()
    }
}

@Composable
private fun NextTrip(travels: Travels, countries: Map<String, Country>, today: LocalDate, onPlan: (String) -> Unit, onAddPlan: () -> Unit) {
    val plan = remember(travels, today) { nextPlan(travels.plans, today) }
    val country = plan?.let { countries[it.country] }
    Visa(onClick = { if (plan != null) onPlan(plan.id) else onAddPlan() }) {
        Row(
            Modifier.padding(start = 16.dp, end = 14.dp, top = 12.dp, bottom = 12.dp),
            horizontalArrangement = Arrangement.spacedBy(10.dp), verticalAlignment = Alignment.CenterVertically,
        ) {
            Column(Modifier.weight(1f)) {
                if (plan != null && country != null) {
                    Text("Next trip", style = Small)
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
                        Text(
                            country.name, Modifier.weight(1f, fill = false), style = Title.copy(fontSize = 28.sp, lineHeight = 32.sp),
                            maxLines = 2, overflow = TextOverflow.Ellipsis,
                        )
                        Flag(country.flag, 24.sp)
                    }
                    Text(plan.date!!.label(), style = Body)
                } else {
                    Text("No trip planned", style = Title.copy(fontSize = 26.sp, lineHeight = 30.sp))
                    Text("Add a country and a date to start a countdown", style = Small)
                }
            }
            if (plan != null) badge(plan, today).let { (big, small) -> CountdownRing(big, small, Pass.Ink, Modifier.size(96.dp)) }
            else EmptyStamp(StampShape.Round, Pass.Ink, Modifier.size(72.dp)) { androidx.compose.material3.Icon(Icons.Add, null, tint = Pass.Ink) }
        }
    }
}

@Composable
private fun GlobeMap(
    travels: Travels, countries: Map<String, Country>, camera: MutableState<Camera>, onCountry: (String) -> Unit, modifier: Modifier,
) {
    val context = LocalContext.current
    val density = LocalDensity.current
    val scope = rememberCoroutineScope()
    var motion by remember { mutableStateOf<Job?>(null) }
    var broken by remember { mutableStateOf(false) }
    val raster by produceState<EarthRaster?>(null) { value = withContext(Dispatchers.IO) { runCatching { EarthRaster.get(context) }.getOrNull() } }
    val open by rememberUpdatedState(onCountry)
    val visited = travels.visited
    val planned = travels.planned - visited
    BoxWithConstraints(modifier) {
        val width = with(density) { maxWidth.toPx() }
        val height = with(density) { maxHeight.toPx() }
        // The title and the next trip take up the top and bottom, and the globe sits between them.
        val middleY = height * .08f
        val short = minOf(width, height * .62f)
        fun radius(c: Camera) = c.radius(short, short)
        val center = Offset(width / 2, height / 2 - middleY)

        fun stop() { motion?.cancel(); motion = null }
        fun glide(target: Camera) {
            stop()
            val from = camera.value
            motion = scope.launch { animate(0f, 1f) { v, _ -> camera.value = from.lerpTo(target, v) } }
        }

        if (broken) {
            Text(
                "This phone can't draw the globe. Your countries are all under Flags.",
                Modifier.align(Alignment.Center).padding(40.dp), style = Body,
            )
        } else if (!LocalInspectionMode.current) {
            AndroidView(
                factory = { GlobeView(it) { broken = true } },
                update = { it.show(GlobeFrame(camera.value, radius(camera.value), middleY, density.density), visited, planned) },
                modifier = Modifier.fillMaxSize(),
            )
        }
        val spots = remember(visited, planned, raster) {
            val tiny = raster?.tiny.orEmpty()
            planned.mapNotNull { countries[it] }.map { it to true } + visited.filter { it in tiny }.mapNotNull { countries[it] }.map { it to false }
        }
        Canvas(
            Modifier.fillMaxSize()
                .semantics { contentDescription = "Globe with ${visited.size} visited countries. Use Search countries to choose one." }
                .pointerInput(Unit) {
                    awaitEachGesture {
                        val tracker = VelocityTracker()
                        val down = awaitFirstDown(requireUnconsumed = false)
                        stop()
                        tracker.addPosition(down.uptimeMillis, down.position)
                        var fingers = 1
                        var moved = false
                        do {
                            val event = awaitPointerEvent(PointerEventPass.Initial)
                            val active = event.changes.filter { it.pressed }
                            fingers = maxOf(fingers, active.size)
                            if (active.size == 1 && fingers == 1) {
                                val change = active.first()
                                if ((change.position - down.position).getDistance() > viewConfiguration.touchSlop) moved = true
                                tracker.addPosition(change.uptimeMillis, change.position)
                            }
                        } while (active.isNotEmpty())
                        if (fingers == 1 && moved) {
                            val v = tracker.calculateVelocity()
                            motion = scope.launch {
                                var last = Offset.Zero
                                AnimationState(Offset.VectorConverter, Offset.Zero, Offset(v.x, v.y)).animateDecay(exponentialDecay(1.4f)) {
                                    val step = value - last
                                    last = value
                                    camera.value = camera.value.let { it.panned(step.x, step.y, radius(it)) }
                                }
                            }
                        }
                    }
                }
                .pointerInput(raster, width, height, spots) {
                    detectTapGestures(
                        onDoubleTap = { glide(if (camera.value.scale > 1.5f) camera.value.copy(scale = 1f) else camera.value.copy(scale = 3f)) },
                        onTap = { at ->
                            val c = camera.value
                            val r = radius(c)
                            val reach = 24.dp.toPx()
                            // Rings and dots come first, since their countries can be too small to hit.
                            val spot = spots.map { (country, _) -> country to c.project(country.longitude, country.latitude) }
                                .filter { it.second.third > 0 }
                                .map { (country, p) -> country to (center + Offset(p.first * r, p.second * r) - at).getDistance() }
                                .filter { it.second < reach }.minByOrNull { it.second }?.first?.code
                            val under = c.pixel(at.x - center.x, at.y - center.y, r)?.let { raster?.codeAt(it) }
                            val code = if (under != null && under in countries) under else spot
                            if (code != null) open(code)
                        },
                    )
                }
                .pointerInput(width, height) {
                    detectTransformGestures { _, pan, zoom, _ ->
                        val c = camera.value.let { it.copy(scale = (it.scale * zoom).coerceIn(1f, MaxZoom)) }
                        camera.value = c.panned(pan.x, pan.y, radius(c))
                    }
                },
        ) {
            val c = camera.value
            val r = radius(c)
            val d = 1.dp.toPx()
            for ((country, isPlan) in spots) {
                val (x, y, depth) = c.project(country.longitude, country.latitude)
                if (depth < .12f) continue
                val at = center + Offset(x * r, y * r)
                if (isPlan) {
                    drawCircle(Pass.Red, 15 * d, at, style = Stroke(1.8f * d, pathEffect = PathEffect.dashPathEffect(floatArrayOf(4.5f * d, 3 * d))))
                } else {
                    drawCircle(Color.White, 4.5f * d, at)
                    drawCircle(Pass.Ink, 3.2f * d, at)
                }
            }
        }
    }
}
