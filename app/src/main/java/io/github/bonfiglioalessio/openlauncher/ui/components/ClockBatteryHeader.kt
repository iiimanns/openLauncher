package io.github.bonfiglioalessio.openlauncher.ui.components

import android.content.BroadcastReceiver
import android.content.Context
import kotlin.math.sin
import kotlin.math.cos
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.geometry.Offset
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.border
import android.net.Uri
import android.content.Intent
import android.content.IntentFilter
import android.graphics.Paint as AndroidPaint
import android.graphics.Path as AndroidPath
import android.graphics.RectF
import android.os.BatteryManager
import androidx.annotation.DrawableRes
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.ripple
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.nativeCanvas
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.LineHeightStyle
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.text.withStyle
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import io.github.bonfiglioalessio.openlauncher.R
import io.github.bonfiglioalessio.openlauncher.data.weather.WeatherConditionKind
import io.github.bonfiglioalessio.openlauncher.data.weather.WeatherSnapshot
import io.github.bonfiglioalessio.openlauncher.data.weather.WeatherTempUnit
import io.github.bonfiglioalessio.openlauncher.data.weather.formatWeatherTemperature
import io.github.bonfiglioalessio.openlauncher.data.weather.isWeatherSnapshotFresh
import io.github.bonfiglioalessio.openlauncher.data.weather.resolveWeatherConditionKind
import io.github.bonfiglioalessio.openlauncher.ui.theme.DigitalSevenSegment
import io.github.bonfiglioalessio.openlauncher.ui.theme.HomeTextColor
import io.github.bonfiglioalessio.openlauncher.ui.theme.LocalOverlayText
import io.github.bonfiglioalessio.openlauncher.ui.theme.WallpaperTextShadow
import io.github.bonfiglioalessio.openlauncher.util.AppFontPreset
import io.github.bonfiglioalessio.openlauncher.util.ClockFontPreset
import io.github.bonfiglioalessio.openlauncher.util.ClockFontWeight
import io.github.bonfiglioalessio.openlauncher.util.ClockFormat
import io.github.bonfiglioalessio.openlauncher.util.ClockFontSpec
import io.github.bonfiglioalessio.openlauncher.util.ClockStyle
import io.github.bonfiglioalessio.openlauncher.util.customAppFontVersion
import io.github.bonfiglioalessio.openlauncher.util.resolveClockFontSpec
import io.github.bonfiglioalessio.openlauncher.util.resolveClockOutlineTypeface
import java.text.SimpleDateFormat
import java.util.Date

@OptIn(ExperimentalFoundationApi::class)
@Composable
fun ClockBatteryHeader(
    onClockClick: () -> Unit,
    onDateClick: () -> Unit,
    clockFontPreset: String = ClockFontPreset.JOSEFIN_SANS.id,
    clockFontWeight: String = ClockFontWeight.BOLD.id,
    clockFontCustomName: String? = null,
    appFontPreset: String = AppFontPreset.DEFAULT.id,
    clockStyle: String = ClockStyle.OUTLINE.id,
    clockFormat: String = ClockFormat.SYSTEM.id,
    weather: WeatherSnapshot? = null,
    weatherTempUnit: WeatherTempUnit = WeatherTempUnit.AUTO,
    onWeatherClick: (() -> Unit)? = null,
    onWeatherLongClick: (() -> Unit)? = null,
    modifier: Modifier = Modifier,
) {
    val context = LocalContext.current
    val lifecycleOwner = LocalLifecycleOwner.current
    var currentTimeMs by remember { mutableLongStateOf(System.currentTimeMillis()) }
    DockStore.load(context)
    val greeting = DockStore.greeting
    val greetingAtStart = DockStore.greetingAtStart
    var batteryPercent by remember { mutableIntStateOf(readBatteryPercent(context)) }

    DisposableEffect(context, lifecycleOwner) {
        val receiver = object : BroadcastReceiver() {
            override fun onReceive(ctx: Context?, intent: Intent?) {
                when (intent?.action) {
                    Intent.ACTION_BATTERY_CHANGED -> {
                        val level = intent.getIntExtra(BatteryManager.EXTRA_LEVEL, -1)
                        val scale = intent.getIntExtra(BatteryManager.EXTRA_SCALE, -1)
                        if (level >= 0 && scale > 0) {
                            batteryPercent = (level * 100) / scale
                        }
                    }
                    Intent.ACTION_TIME_TICK,
                    Intent.ACTION_TIME_CHANGED,
                    Intent.ACTION_TIMEZONE_CHANGED,
                    -> {
                        currentTimeMs = System.currentTimeMillis()
                    }
                }
            }
        }
        val filter = IntentFilter().apply {
            addAction(Intent.ACTION_TIME_TICK)
            addAction(Intent.ACTION_TIME_CHANGED)
            addAction(Intent.ACTION_TIMEZONE_CHANGED)
            addAction(Intent.ACTION_BATTERY_CHANGED)
        }
        var isRegistered = false
        var initialAttach = true

        fun applyBatteryIntent(intent: Intent?) {
            val level = intent?.getIntExtra(BatteryManager.EXTRA_LEVEL, -1) ?: -1
            val scale = intent?.getIntExtra(BatteryManager.EXTRA_SCALE, -1) ?: -1
            if (level >= 0 && scale > 0) {
                batteryPercent = (level * 100) / scale
            }
        }

        fun register() {
            val fromInitialAttach = initialAttach
            initialAttach = false
            if (!isRegistered) {
                val sticky = context.registerReceiver(receiver, filter)
                isRegistered = true
                if (fromInitialAttach) {
                    applyBatteryIntent(sticky)
                    return
                }
            }
            currentTimeMs = System.currentTimeMillis()
            batteryPercent = readBatteryPercent(context)
        }

        fun unregister() {
            if (isRegistered) {
                runCatching { context.unregisterReceiver(receiver) }
                isRegistered = false
            }
        }

        if (lifecycleOwner.lifecycle.currentState.isAtLeast(Lifecycle.State.STARTED)) {
            register()
        }
        val observer = LifecycleEventObserver { _, event ->
            when (event) {
                Lifecycle.Event.ON_START -> register()
                Lifecycle.Event.ON_STOP -> unregister()
                else -> Unit
            }
        }
        lifecycleOwner.lifecycle.addObserver(observer)
        onDispose {
            lifecycleOwner.lifecycle.removeObserver(observer)
            unregister()
        }
    }

    val date = remember(currentTimeMs / 60_000L) { Date(currentTimeMs) }
    val locale = rememberAppLocale()
    // Re-read each minute: the phone's 24-hour setting can change while Home is open.
    val use24h = remember(clockFormat, currentTimeMs / 60_000L) {
        ClockFormat.fromId(clockFormat).is24Hour(context)
    }
    val hoursFormat = remember(locale, use24h) { SimpleDateFormat(if (use24h) "HH" else "h", locale) }
    val minutesFormat = remember(locale) { SimpleDateFormat("mm", locale) }
    val dateFormat = remember(locale) { SimpleDateFormat("EEE d MMM", locale) }
    val overlayTextColor = LocalOverlayText.current.text
    val haptic = LocalHapticFeedback.current
    val formattedDate = remember(date, locale) {
        dateFormat.format(date)
            .lowercase(locale)
            .replace(".", "")
            .replaceFirstChar { ch ->
                if (ch.isLowerCase()) ch.titlecase(locale) else ch.toString()
            }
    }

    val appFontVersion by customAppFontVersion.collectAsState()
    val fontSpec = remember(clockFontPreset, clockFontWeight, clockFontCustomName, appFontPreset, appFontVersion) {
        resolveClockFontSpec(context, clockFontPreset, appFontPreset, clockFontWeight)
    }
    val resolvedStyle = remember(clockStyle) { ClockStyle.fromId(clockStyle) }
    val subtitleStyle = MaterialTheme.typography.titleMedium.copy(
        fontSize = 16.sp,
        lineHeight = 22.sp,
        fontWeight = FontWeight.Medium,
        letterSpacing = (-0.15).sp,
        fontFeatureSettings = "tnum",
        shadow = LocalOverlayText.current.shadow,
        lineHeightStyle = LineHeightStyle(
            alignment = LineHeightStyle.Alignment.Center,
            trim = LineHeightStyle.Trim.Both,
        ),
    )
    val activeWeather = remember(weather, currentTimeMs / 60_000L) {
        weather?.takeIf { isWeatherSnapshotFresh(it, maxOf(currentTimeMs, System.currentTimeMillis())) }
    }

    Column(modifier = modifier.fillMaxWidth()) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            ClockTimeText(
                hours = hoursFormat.format(date),
                minutes = minutesFormat.format(date),
                fontSpec = fontSpec,
                style = resolvedStyle,
                clockFontPreset = clockFontPreset,
                clockFontWeight = clockFontWeight,
                clockFontCustomName = clockFontCustomName,
                appFontPreset = appFontPreset,
                appFontVersion = appFontVersion,
                modifier = Modifier.clickable(
                    interactionSource = remember { MutableInteractionSource() },
                    indication = null,
                    onClick = onClockClick,
                ),
            )
            val pill = DockStore.searchPill
            if (pill != SearchPillSize.OFF) {
                Box(
                    modifier = Modifier
                        .weight(1f)
                        .padding(start = 12.dp),
                    contentAlignment = Alignment.CenterEnd,
                ) {
                    GoogleSearchPill(pill.widthDp)
                }
            }
        }
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(top = 6.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier
                    .weight(1f, fill = false)
                    .padding(end = if (activeWeather != null) 12.dp else 0.dp)
                    .clip(RoundedCornerShape(8.dp))
                    .clickable(
                        interactionSource = remember { MutableInteractionSource() },
                        indication = ripple(color = overlayTextColor),
                        onClick = onDateClick,
                    )
                    .padding(top = 4.dp, bottom = 4.dp, end = 4.dp),
            ) {
                if (greeting.isNotEmpty() && greetingAtStart) {
                    Text(
                        text = greeting,
                        style = subtitleStyle,
                        color = overlayTextColor.copy(alpha = 0.94f),
                        maxLines = 1,
                        softWrap = false,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.weight(1f, fill = false),
                    )
                    HeaderDot(overlayTextColor)
                }
                Text(
                    text = formattedDate,
                    style = subtitleStyle,
                    color = overlayTextColor.copy(alpha = 0.94f),
                    maxLines = 1,
                    softWrap = false,
                    overflow = TextOverflow.Ellipsis,
                    // With a greeting, the date keeps its full width and the greeting is cut first.
                    modifier = if (greeting.isEmpty()) Modifier.weight(1f, fill = false) else Modifier,
                )
                if (batteryPercent >= 0) {
                    Spacer(modifier = Modifier.width(8.dp))
                    Box(
                        modifier = Modifier
                            .size(3.dp)
                            .clip(CircleShape)
                            .background(overlayTextColor.copy(alpha = 0.42f)),
                    )
                    Spacer(modifier = Modifier.width(8.dp))
                    Text(
                        text = "$batteryPercent%",
                        style = subtitleStyle,
                        color = overlayTextColor.copy(alpha = 0.72f),
                        maxLines = 1,
                        softWrap = false,
                    )
                }
                if (greeting.isNotEmpty() && !greetingAtStart) {
                    HeaderDot(overlayTextColor)
                    Text(
                        text = greeting,
                        style = subtitleStyle,
                        color = overlayTextColor.copy(alpha = 0.94f),
                        maxLines = 1,
                        softWrap = false,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.weight(1f, fill = false),
                    )
                }
            }
            if (activeWeather != null) {
                val conditionKind = resolveWeatherConditionKind(
                    code = activeWeather.conditionCode,
                    nowSec = currentTimeMs / 1000L,
                    sunRiseSec = activeWeather.sunRiseSec,
                    sunSetSec = activeWeather.sunSetSec,
                )
                val tempDisplay = formatWeatherTemperature(
                    tempKelvin = activeWeather.tempKelvin,
                    unit = weatherTempUnit,
                    locale = locale,
                    includeUnitSymbol = false,
                )
                val tempFull = formatWeatherTemperature(
                    tempKelvin = activeWeather.tempKelvin,
                    unit = weatherTempUnit,
                    locale = locale,
                    includeUnitSymbol = true,
                )
                val openWeatherLabel = stringResource(R.string.weather_open_app_cd)
                val weatherA11y = buildList {
                    add(tempFull)
                    if (activeWeather.conditionLabel.isNotBlank()) add(activeWeather.conditionLabel)
                    if (activeWeather.location.isNotBlank()) add(activeWeather.location)
                    add(openWeatherLabel)
                }.joinToString(", ")
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier
                        .semantics(mergeDescendants = true) {
                            contentDescription = weatherA11y
                        }
                        .clip(RoundedCornerShape(8.dp))
                        .combinedClickable(
                            interactionSource = remember { MutableInteractionSource() },
                            indication = ripple(color = overlayTextColor),
                            onClick = { onWeatherClick?.invoke() },
                            onLongClick = onWeatherLongClick?.let { callback ->
                                {
                                    haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                                    callback()
                                }
                            },
                        )
                        .padding(start = 6.dp, top = 4.dp, bottom = 4.dp),
                ) {
                    Icon(
                        painter = painterResource(weatherConditionIconRes(conditionKind)),
                        contentDescription = null,
                        tint = overlayTextColor.copy(alpha = 0.94f),
                        modifier = Modifier.size(16.dp),
                    )
                    Spacer(modifier = Modifier.width(5.dp))
                    Text(
                        text = tempDisplay,
                        style = subtitleStyle.copy(lineHeight = 18.sp),
                        color = overlayTextColor.copy(alpha = 0.94f),
                        maxLines = 1,
                        softWrap = false,
                    )
                }
            }
        }
    }
}

@DrawableRes
internal fun weatherConditionIconRes(kind: WeatherConditionKind): Int = when (kind) {
    WeatherConditionKind.CLEAR_DAY -> R.drawable.ic_weather_clear_day
    WeatherConditionKind.CLEAR_NIGHT -> R.drawable.ic_weather_clear_night
    WeatherConditionKind.PARTLY_CLOUDY_DAY -> R.drawable.ic_weather_partly_cloudy_day
    WeatherConditionKind.PARTLY_CLOUDY_NIGHT -> R.drawable.ic_weather_partly_cloudy_night
    WeatherConditionKind.CLOUDY -> R.drawable.ic_weather_cloudy
    WeatherConditionKind.RAIN -> R.drawable.ic_weather_rain
    WeatherConditionKind.THUNDERSTORM -> R.drawable.ic_weather_thunderstorm
    WeatherConditionKind.SNOW -> R.drawable.ic_weather_snow
    WeatherConditionKind.FOG -> R.drawable.ic_weather_fog
    WeatherConditionKind.WIND -> R.drawable.ic_weather_wind
    WeatherConditionKind.UNKNOWN -> R.drawable.ic_weather_cloudy
}

@Composable
fun ClockTimeText(
    hours: String,
    minutes: String,
    fontSpec: ClockFontSpec,
    style: ClockStyle,
    scale: Float = 1f,
    clockFontPreset: String = ClockFontPreset.JOSEFIN_SANS.id,
    clockFontWeight: String = ClockFontWeight.BOLD.id,
    clockFontCustomName: String? = null,
    appFontPreset: String = AppFontPreset.DEFAULT.id,
    appFontVersion: Int = 0,
    modifier: Modifier = Modifier,
) {
    val baseStyle = MaterialTheme.typography.displayLarge
    val overlayText = LocalOverlayText.current
    val textColor = overlayText.text
    val textShadow = overlayText.shadow
    when (style) {
        ClockStyle.CLASSIC,
        ClockStyle.MINIMAL,
        -> {
            val isMinimal = style == ClockStyle.MINIMAL
            val fontSizeSp = (if (isMinimal) 58f else 62f) * scale
            val lineHeightSp = (if (isMinimal) 60f else 64f) * scale
            val letterSpacingSp = (if (isMinimal) 1.5f else -1.2f) * scale
            val weight = fontSpec.fontWeight
            val colonAlpha = if (isMinimal) 0.40f else 0.62f

            val textStyle = remember(baseStyle, fontSpec, weight, fontSizeSp, lineHeightSp, letterSpacingSp, textShadow) {
                baseStyle.copy(
                    fontFamily = fontSpec.fontFamily,
                    fontWeight = weight,
                    fontSize = fontSizeSp.sp,
                    lineHeight = lineHeightSp.sp,
                    letterSpacing = letterSpacingSp.sp,
                    fontFeatureSettings = "tnum",
                    shadow = textShadow,
                )
            }
            val timeAnnotated = remember(hours, minutes, colonAlpha, textColor) {
                buildAnnotatedString {
                    append(hours)
                    withStyle(SpanStyle(color = textColor.copy(alpha = colonAlpha))) {
                        append(":")
                    }
                    append(minutes)
                }
            }
            Text(
                text = timeAnnotated,
                style = textStyle,
                color = textColor,
                modifier = modifier,
            )
        }

        ClockStyle.OUTLINE -> {
            val timeText = remember(hours, minutes) { "$hours:$minutes" }
            CleanOutlineClockText(
                timeText = timeText,
                clockFontPreset = clockFontPreset,
                clockFontWeight = clockFontWeight,
                clockFontCustomName = clockFontCustomName,
                appFontPreset = appFontPreset,
                appFontVersion = appFontVersion,
                scale = scale,
                modifier = modifier,
            )
        }

        ClockStyle.STACKED -> {
            val isDigital = fontSpec.fontFamily == DigitalSevenSegment
            val lineSize = (58f * scale).sp
            val lineHeight = ((if (isDigital) 60f else 56f) * scale).sp
            val rowSpacing = ((if (isDigital) 5f else 0f) * scale).dp
            val tracking = ((if (isDigital) 0.5f else -1.5f) * scale).sp
            val hourStyle = remember(baseStyle, fontSpec, lineSize, lineHeight, tracking, textShadow) {
                baseStyle.copy(
                    fontFamily = fontSpec.fontFamily,
                    fontWeight = fontSpec.fontWeight,
                    fontSize = lineSize,
                    lineHeight = lineHeight,
                    letterSpacing = tracking,
                    fontFeatureSettings = "tnum",
                    shadow = textShadow,
                )
            }
            val minStyle = remember(baseStyle, fontSpec, lineSize, lineHeight, tracking, textShadow) {
                baseStyle.copy(
                    fontFamily = fontSpec.fontFamily,
                    fontWeight = FontWeight.Light,
                    fontSize = lineSize,
                    lineHeight = lineHeight,
                    letterSpacing = tracking,
                    fontFeatureSettings = "tnum",
                    shadow = textShadow,
                )
            }
            Column(
                modifier = modifier,
                verticalArrangement = Arrangement.spacedBy(rowSpacing),
            ) {
                Text(text = hours, style = hourStyle, color = textColor)
                Text(text = minutes, style = minStyle, color = textColor.copy(alpha = 0.85f))
            }
        }

        ClockStyle.JUMBO,
        ClockStyle.DUO,
        ClockStyle.HEAVY,
        ClockStyle.CAPSULE,
        ClockStyle.TILES,
        ClockStyle.ANALOG,
        -> ExtraClockStyle(hours, minutes, fontSpec, style, scale, modifier)
    }
}

@Composable
private fun ExtraClockStyle(
    hours: String,
    minutes: String,
    fontSpec: ClockFontSpec,
    style: ClockStyle,
    scale: Float,
    modifier: Modifier,
) {
    val overlayText = LocalOverlayText.current
    val color = overlayText.text
    val base = MaterialTheme.typography.displayLarge.copy(
        fontFamily = fontSpec.fontFamily,
        fontWeight = fontSpec.fontWeight,
        fontFeatureSettings = "tnum",
        letterSpacing = 0.sp,
        shadow = overlayText.shadow,
    )
    fun sized(size: Float, weight: FontWeight = fontSpec.fontWeight) =
        base.copy(fontSize = (size * scale).sp, lineHeight = (size * 1.05f * scale).sp, fontWeight = weight)
    val description = Modifier.semantics(mergeDescendants = true) { contentDescription = "$hours:$minutes" }

    when (style) {
        ClockStyle.JUMBO -> Text(
            text = "$hours:$minutes",
            style = sized(82f, FontWeight.Thin),
            color = color,
            maxLines = 1,
            softWrap = false,
            modifier = modifier,
        )

        ClockStyle.DUO -> Row(modifier = modifier.then(description)) {
            Text(text = hours, style = sized(66f, FontWeight.Black), color = color)
            Text(text = minutes, style = sized(66f, FontWeight.Thin), color = color.copy(alpha = 0.85f))
        }

        ClockStyle.HEAVY -> Column(
            modifier = modifier.then(description),
            verticalArrangement = Arrangement.spacedBy((-10f * scale).dp),
        ) {
            Text(text = hours, style = sized(76f, FontWeight.Black), color = color)
            Text(text = minutes, style = sized(76f, FontWeight.Black), color = color.copy(alpha = 0.55f))
        }

        ClockStyle.CAPSULE -> Box(
            modifier = modifier
                .clip(RoundedCornerShape(percent = 50))
                .background(color.copy(alpha = 0.16f))
                .padding(horizontal = (24f * scale).dp, vertical = (8f * scale).dp),
        ) {
            Text(text = "$hours:$minutes", style = sized(48f), color = color, maxLines = 1, softWrap = false)
        }

        ClockStyle.TILES -> Row(
            modifier = modifier.then(description),
            horizontalArrangement = Arrangement.spacedBy((8f * scale).dp),
        ) {
            listOf(hours, minutes).forEach { part ->
                Box(
                    modifier = Modifier
                        .size((80f * scale).dp)
                        .clip(RoundedCornerShape((20f * scale).dp))
                        .background(color.copy(alpha = 0.16f)),
                    contentAlignment = Alignment.Center,
                ) {
                    Text(text = part, style = sized(42f), color = color, maxLines = 1, softWrap = false)
                }
            }
        }

        else -> {
            val minute = minutes.toIntOrNull() ?: 0
            val hour = (hours.toIntOrNull() ?: 0) % 12
            Canvas(modifier = modifier.size((112f * scale).dp).then(description)) {
                val radius = size.minDimension / 2f
                val stroke = 3.dp.toPx() * scale
                drawCircle(color = color.copy(alpha = 0.14f), radius = radius)
                drawCircle(color = color.copy(alpha = 0.7f), radius = radius - stroke / 2f, style = Stroke(stroke / 2f))
                fun hand(turns: Float, length: Float, width: Float) {
                    val angle = turns * 2.0 * Math.PI - Math.PI / 2.0
                    drawLine(
                        color = color,
                        start = center,
                        end = Offset(
                            center.x + (cos(angle) * radius * length).toFloat(),
                            center.y + (sin(angle) * radius * length).toFloat(),
                        ),
                        strokeWidth = width,
                        cap = StrokeCap.Round,
                    )
                }
                hand((hour + minute / 60f) / 12f, 0.5f, stroke * 1.8f)
                hand(minute / 60f, 0.74f, stroke)
                drawCircle(color = color, radius = stroke * 1.4f)
            }
        }
    }
}

@Composable
private fun HeaderDot(color: Color) {
    Box(
        modifier = Modifier
            .padding(horizontal = 8.dp)
            .size(3.dp)
            .clip(CircleShape)
            .background(color.copy(alpha = 0.42f)),
    )
}

@Composable
private fun GoogleSearchPill(widthDp: Int) {
    val context = LocalContext.current
    val color = LocalOverlayText.current.text
    Row(
        modifier = Modifier
            .width(widthDp.dp)
            .height(44.dp)
            .clip(RoundedCornerShape(percent = 50))
            .background(color.copy(alpha = 0.14f))
            .border(1.dp, color.copy(alpha = 0.22f), RoundedCornerShape(percent = 50))
            .clickable { openGoogleSearch(context) }
            .padding(horizontal = 14.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Canvas(modifier = Modifier.size(16.dp)) {
            val stroke = 2.dp.toPx()
            drawCircle(color, radius = size.width * 0.33f, center = Offset(size.width * 0.4f, size.height * 0.4f), style = Stroke(stroke))
            drawLine(color, Offset(size.width * 0.66f, size.height * 0.66f), Offset(size.width * 0.94f, size.height * 0.94f), stroke, StrokeCap.Round)
        }
        Spacer(modifier = Modifier.width(8.dp))
        Text(
            text = "Google",
            style = MaterialTheme.typography.labelLarge,
            color = color.copy(alpha = 0.9f),
            maxLines = 1,
            softWrap = false,
        )
    }
}

private fun openGoogleSearch(context: Context) {
    val search = Intent("android.search.action.GLOBAL_SEARCH")
        .setPackage("com.google.android.googlequicksearchbox")
        .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
    if (runCatching { context.startActivity(search) }.isSuccess) return
    runCatching {
        context.startActivity(
            Intent(Intent.ACTION_VIEW, Uri.parse("https://www.google.com"))
                .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK),
        )
    }
}

private data class PreparedOutlineClock(
    val path: AndroidPath,
    val widthPx: Float,
    val heightPx: Float,
)

@Composable
private fun CleanOutlineClockText(
    timeText: String,
    clockFontPreset: String,
    clockFontWeight: String,
    clockFontCustomName: String?,
    appFontPreset: String,
    appFontVersion: Int,
    scale: Float,
    modifier: Modifier = Modifier,
) {
    val context = LocalContext.current
    val density = LocalDensity.current
    val typeface = remember(context, clockFontPreset, clockFontWeight, clockFontCustomName, appFontPreset, appFontVersion) {
        resolveClockOutlineTypeface(context, clockFontPreset, appFontPreset, clockFontWeight)
    }
    val textSizePx = with(density) { (64f * scale).sp.toPx() }
    val strokePx = with(density) { (1.45f * scale).dp.toPx().coerceAtLeast(1.2f) }
    val shadowOffsetPx = with(density) { (1f * scale).dp.toPx() }

    val prepared = remember(timeText, typeface, textSizePx, strokePx, shadowOffsetPx) {
        val measurePaint = AndroidPaint(AndroidPaint.ANTI_ALIAS_FLAG).apply {
            this.typeface = typeface
            this.textSize = textSizePx
            letterSpacing = 0.045f
            fontFeatureSettings = "tnum"
        }

        val rawPath = AndroidPath()
        measurePaint.getTextPath(timeText, 0, timeText.length, 0f, 0f, rawPath)
        rawPath.fillType = AndroidPath.FillType.WINDING

        val simplified = AndroidPath()
        val ok = simplified.op(rawPath, AndroidPath(), AndroidPath.Op.UNION)
        val finalPath = if (ok && !simplified.isEmpty) simplified else rawPath

        val refPath = AndroidPath()
        measurePaint.getTextPath("08", 0, 2, 0f, 0f, refPath)
        val refBounds = RectF()
        refPath.computeBounds(refBounds, true)

        val textBounds = RectF()
        finalPath.computeBounds(textBounds, true)

        val pad = strokePx * 0.75f
        val topRef = minOf(refBounds.top, textBounds.top)
        val bottomRef = maxOf(refBounds.bottom, textBounds.bottom)
        finalPath.offset(-textBounds.left + pad, -topRef + pad)

        PreparedOutlineClock(
            path = finalPath,
            widthPx = (textBounds.width() + pad * 2f).coerceAtLeast(1f),
            heightPx = (bottomRef - topRef + pad * 2f + shadowOffsetPx).coerceAtLeast(1f),
        )
    }

    val overlayText = LocalOverlayText.current
    val fgColorInt = overlayText.text.toArgb()
    val shadowColorInt = if (overlayText.shadow != null) {
        Color.Black.copy(alpha = 0.38f).toArgb()
    } else {
        Color.Transparent.toArgb()
    }
    val shadowPaint = remember(strokePx, shadowColorInt) {
        AndroidPaint(AndroidPaint.ANTI_ALIAS_FLAG).apply {
            style = AndroidPaint.Style.STROKE
            strokeJoin = AndroidPaint.Join.ROUND
            strokeCap = AndroidPaint.Cap.ROUND
            strokeWidth = strokePx
            color = shadowColorInt
        }
    }
    val fgPaint = remember(strokePx, fgColorInt) {
        AndroidPaint(AndroidPaint.ANTI_ALIAS_FLAG).apply {
            style = AndroidPaint.Style.STROKE
            strokeJoin = AndroidPaint.Join.ROUND
            strokeCap = AndroidPaint.Cap.ROUND
            strokeWidth = strokePx
            color = fgColorInt
        }
    }

    val widthDp = with(density) { prepared.widthPx.toDp() }
    val heightDp = with(density) { prepared.heightPx.toDp() }

    Canvas(
        modifier = modifier
            .size(widthDp, heightDp)
            .semantics { contentDescription = timeText },
    ) {
        val canvas = drawContext.canvas.nativeCanvas
        canvas.save()
        canvas.translate(0f, shadowOffsetPx)
        canvas.drawPath(prepared.path, shadowPaint)
        canvas.restore()
        canvas.drawPath(prepared.path, fgPaint)
    }
}

private fun readBatteryPercent(context: Context): Int {
    val bm = context.getSystemService(Context.BATTERY_SERVICE) as? BatteryManager ?: return -1
    val pct = bm.getIntProperty(BatteryManager.BATTERY_PROPERTY_CAPACITY)
    return if (pct in 0..100) pct else -1
}
