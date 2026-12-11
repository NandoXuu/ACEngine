package com.cengine.ide.render

import android.graphics.LinearGradient
import android.graphics.BitmapFactory
import android.graphics.RuntimeShader
import android.graphics.Shader
import android.content.Context
import android.hardware.Sensor
import android.hardware.SensorEvent
import android.hardware.SensorEventListener
import android.hardware.SensorManager
import android.os.Build
import androidx.annotation.RequiresApi
import androidx.compose.foundation.background
import androidx.compose.foundation.Image
import androidx.compose.foundation.layout.*
import androidx.compose.material3.Button
import androidx.compose.material3.Text
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.graphics.ShaderBrush
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.TextUnit
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.unit.IntOffset
import kotlin.math.roundToInt
import com.cengine.ide.model.UiNode
import java.io.File
import kotlinx.coroutines.delay
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

private const val TIME_PLACEHOLDER = "{time}"
private const val DEFAULT_CLOCK_FORMAT = "HH:mm"

@Composable
fun ScreenPreview(
    screen: UiNode,
    modifier: Modifier = Modifier,
    background: Color? = Color(0xFF101318),
    projectDirectory: File? = null,
    onAction: (String) -> Unit = {},
) {
    val now = rememberNowMillis()
    val motion = rememberMotion(screen)
    val wallpaperPath = screen.attributes["wallpaperSrc"]
    val wallpaperBitmap = remember(projectDirectory, wallpaperPath) {
        if (projectDirectory != null && !wallpaperPath.isNullOrBlank()) {
            runCatching {
                val root = projectDirectory.canonicalFile
                val clean = wallpaperPath.replace('\\\\', '/').removePrefix("./").removePrefix("/")
                val candidates = if ('/' in clean) listOf(clean) else listOf(clean, "assets/$clean")
                val asset = candidates.asSequence()
                    .map { File(root, it).canonicalFile }
                    .firstOrNull { it.path.startsWith(root.path + File.separator) && it.isFile }
                asset?.let { BitmapFactory.decodeFile(it.absolutePath)?.asImageBitmap() }
            }.getOrNull()
        } else null
    }
    val base = if (background != null) modifier.background(background) else modifier
    Box(base.fillMaxSize()) {
        // Preview is isolated: it never changes the device wallpaper or launcher.
        wallpaperBitmap?.let { bitmap ->
            val scale = when (screen.attributes["wallpaperScale"]) {
                "fitCenter" -> ContentScale.Fit
                "fillBounds" -> ContentScale.FillBounds
                else -> ContentScale.Crop
            }
            Image(bitmap, contentDescription = "Project wallpaper", modifier = Modifier.fillMaxSize(), contentScale = scale)
        }
        Column(
            modifier = Modifier.fillMaxSize().padding(16.dp)
                .offset { IntOffset((motion.first * 0.8f).roundToInt(), (motion.second * 0.8f).roundToInt()) },
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            screen.children.forEach { child -> RenderNode(child, now, onAction) }
        }
    }
}

@Composable
private fun RenderNode(node: UiNode, now: Long, onAction: (String) -> Unit) {
    val modifier = node.layoutModifier()
    val opacity = (node.attributes["opacity"]?.toFloatOrNull() ?: 1f).coerceIn(0f, 1f)
    val shaderNode = node.children.firstOrNull { it.tag == "Shader" }
    val contentModifier = if (shaderNode != null) {
        modifier.then(agslModifier(shaderNode))
    } else modifier

    when (node.tag) {
        "Text", "Label" -> Text(
            text = (node.attributes["value"] ?: node.attributes["text"].orEmpty())
                .replace(TIME_PLACEHOLDER, formatTime(DEFAULT_CLOCK_FORMAT, now)),
            modifier = contentModifier,
            color = node.attributes.color("color", Color.White).let { it.copy(alpha = it.alpha * opacity) },
            fontSize = node.attributes.spValue("size") ?: TextUnit.Unspecified,
            textAlign = if (node.attributes["align"] == "center") TextAlign.Center else TextAlign.Start,
            maxLines = node.attributes["maxLines"]?.toIntOrNull() ?: Int.MAX_VALUE,
        )
        "Clock" -> Text(
            text = formatTime(node.attributes["format"] ?: DEFAULT_CLOCK_FORMAT, now),
            modifier = contentModifier,
            color = node.attributes.color("color", Color.White).let { it.copy(alpha = it.alpha * opacity) },
            fontSize = node.attributes.spValue("size") ?: TextUnit.Unspecified,
        )
        "Button" -> Button(
            onClick = { node.attributes["onClick"]?.let(onAction) },
            modifier = contentModifier,
        ) { Text(node.attributes["text"].orEmpty()) }
        "Row" -> Row(modifier = contentModifier, verticalAlignment = Alignment.CenterVertically) {
            node.children.filterNot { it.tag == "Shader" }.forEach { RenderNode(it, now, onAction) }
        }
        "Column", "Widget", "Folder", "Page", "HomeGrid", "HomePager" -> Column(modifier = contentModifier) {
            node.children.filterNot { it.tag == "Shader" }.forEach { RenderNode(it, now, onAction) }
        }
        "Shader" -> Unit
    }
}

@Composable
private fun agslModifier(shaderNode: UiNode): Modifier {
    if (Build.VERSION.SDK_INT < 33) return Modifier
    val source = shaderNode.text
    return remember(source) {
        runCatching {
            if (source.isBlank()) return@runCatching Modifier
            agslBackground(source)
        }.getOrDefault(Modifier)
    }
}

@RequiresApi(33)
private fun agslBackground(source: String): Modifier {
    // AGSL is compiled by Android's RuntimeShader. The preview supplies a neutral
    // input shader for examples that sample `composable`; invalid shaders fall back safely.
    val runtime = RuntimeShader(source)
    runtime.setInputShader(
        "composable",
        LinearGradient(0f, 0f, 1f, 1f, intArrayOf(0xFF20242C.toInt(), 0xFF20242C.toInt()), null, Shader.TileMode.CLAMP),
    )
    return Modifier.background(ShaderBrush(runtime))
}

@Composable
private fun rememberNowMillis(): Long {
    val now by produceState(initialValue = System.currentTimeMillis()) {
        while (true) {
            value = System.currentTimeMillis()
            delay(1_000L)
        }
    }
    return now
}

private fun formatTime(pattern: String, millis: Long): String =
    runCatching { SimpleDateFormat(pattern, Locale.getDefault()).format(Date(millis)) }
        .getOrDefault("--:--")

private fun UiNode.layoutModifier(): Modifier {
    var modifier: Modifier = Modifier
    attributes["width"]?.let { width ->
        modifier = if (width.endsWith("%")) {
            modifier.fillMaxWidth((width.removeSuffix("%").toFloatOrNull() ?: 100f) / 100f)
        } else {
            attributes.dpValue("width")?.let { modifier.width(it) } ?: modifier
        }
    }
    attributes.dpValue("height")?.let { modifier = modifier.height(it) }
    modifier = modifier.padding(
        start = attributes.dpValue("marginLeft") ?: 0.dp,
        top = attributes.dpValue("marginTop") ?: 0.dp,
        end = attributes.dpValue("marginRight") ?: 0.dp,
        bottom = attributes.dpValue("marginBottom") ?: 0.dp,
    )
    attributes.dpValue("padding")?.let { modifier = modifier.padding(it) }
    return modifier
}

private fun Map<String, String>.dpValue(key: String): Dp? =
    this[key]?.removeSuffix("dp")?.toFloatOrNull()?.dp

private fun Map<String, String>.spValue(key: String): TextUnit? =
    this[key]?.removeSuffix("sp")?.toFloatOrNull()?.sp

private fun Map<String, String>.color(key: String, fallback: Color): Color =
    this[key]?.let(::parseColor) ?: fallback

private fun parseColor(value: String): Color? =
    runCatching { Color(android.graphics.Color.parseColor(value)) }.getOrNull()


@Composable
private fun rememberMotion(screen: UiNode): Pair<Float, Float> {
    val context = LocalContext.current
    var motion by remember { mutableStateOf(0f to 0f) }
    val hasGyroscope = screen.descendants().any { it.tag == "Gyroscope" }
    val hasAccelerometer = screen.descendants().any { it.tag == "Accelerometer" || it.tag == "Gyroscope" }
    DisposableEffect(context, hasGyroscope, hasAccelerometer) {
        val manager = context.getSystemService(Context.SENSOR_SERVICE) as SensorManager
        val gyro = manager.getDefaultSensor(Sensor.TYPE_GYROSCOPE)
        val accelerometer = manager.getDefaultSensor(Sensor.TYPE_ACCELEROMETER)
        val gyroListener = object : SensorEventListener {
            override fun onSensorChanged(event: SensorEvent) {
                val x = (motion.first + event.values[1] * 2.2f).coerceIn(-20f, 20f)
                val y = (motion.second + event.values[0] * 2.2f).coerceIn(-20f, 20f)
                motion = x to y
            }
            override fun onAccuracyChanged(sensor: Sensor?, accuracy: Int) = Unit
        }
        val accelListener = object : SensorEventListener {
            override fun onSensorChanged(event: SensorEvent) {
                if (gyro == null) {
                    val x = (-event.values[0] * 1.8f).coerceIn(-20f, 20f)
                    val y = ((event.values[1] - SensorManager.GRAVITY_EARTH) * 1.8f).coerceIn(-20f, 20f)
                    motion = (motion.first * 0.75f + x * 0.25f) to
                        (motion.second * 0.75f + y * 0.25f)
                }
                // Shake is detected locally for preview feedback; it never triggers device actions.
            }
            override fun onAccuracyChanged(sensor: Sensor?, accuracy: Int) = Unit
        }
        if (hasGyroscope && gyro != null) manager.registerListener(gyroListener, gyro, SensorManager.SENSOR_DELAY_GAME)
        if (hasAccelerometer && (gyro == null || !hasGyroscope) && accelerometer != null) {
            manager.registerListener(accelListener, accelerometer, SensorManager.SENSOR_DELAY_GAME)
        }
        onDispose {
            manager.unregisterListener(gyroListener)
            manager.unregisterListener(accelListener)
        }
    }
    return motion
}
