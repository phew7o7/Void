package com.example.feature.customization.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.core.ui.theme.LocalVoidColors
import com.example.feature.customization.model.parseHexColor
import com.example.feature.customization.model.toHexString

/**
 * Reusable visual color selector supporting Hue, Saturation, Value (Brightness),
 * safe Alpha modulation, and quick preset swatches.
 */
@Composable
fun VoidColorPicker(
    selectedHex: String,
    onColorChanged: (String) -> Unit,
    label: String,
    modifier: Modifier = Modifier,
    allowAlpha: Boolean = false,
    alphaValue: Float = 1.0f,
    onAlphaChanged: ((Float) -> Unit)? = null
) {
    val colors = LocalVoidColors.current
    val currentColor = parseHexColor(selectedHex, Color.White)

    // Convert Compose Color to HSV
    val initialHsv = remember(selectedHex) {
        val hsv = FloatArray(3)
        android.graphics.Color.RGBToHSV(
            (currentColor.red * 255).toInt(),
            (currentColor.green * 255).toInt(),
            (currentColor.blue * 255).toInt(),
            hsv
        )
        hsv
    }

    var hue by remember(selectedHex) { mutableFloatStateOf(initialHsv[0]) }
    var saturation by remember(selectedHex) { mutableFloatStateOf(initialHsv[1]) }
    var value by remember(selectedHex) { mutableFloatStateOf(initialHsv[2]) }

    fun updateColorFromHsv(h: Float, s: Float, v: Float) {
        val rgb = android.graphics.Color.HSVToColor(floatArrayOf(h, s, v))
        val newColor = Color(rgb)
        onColorChanged(newColor.toHexString())
    }

    val swatches = listOf(
        "#070809", // Obsidian
        "#0E1012", // Smoked Spruce
        "#181B1F", // Deep Carbon
        "#242830", // Border Slate
        "#8094A8", // Mist Slate
        "#A0A6B0", // Soft Slate
        "#F0F2F5", // Lunar White
        "#FFFFFF", // Pure Daylight
        "#2B7BB9", // Celestial Cyan
        "#9B51E0", // Void Amethyst
        "#E056FD", // Neon Violet
        "#D9534F", // Ember Crimson
        "#F2994A", // Solar Amber
        "#27AE60"  // Emerald Pine
    )

    Column(
        modifier = modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(14.dp))
            .background(colors.surface)
            .border(BorderStroke(1.dp, colors.borderSubtle), RoundedCornerShape(14.dp))
            .padding(14.dp)
            .testTag("color_picker_${label.lowercase().replace(" ", "_")}")
    ) {
        // Label + Color Preview + Hex representation
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Column {
                Text(
                    text = label,
                    color = colors.primaryText,
                    fontSize = 13.sp,
                    fontWeight = FontWeight.SemiBold
                )
                Text(
                    text = selectedHex.uppercase(),
                    color = colors.mutedText,
                    fontSize = 11.sp,
                    fontFamily = FontFamily.Monospace
                )
            }

            Box(
                modifier = Modifier
                    .size(36.dp)
                    .clip(CircleShape)
                    .background(currentColor)
                    .border(BorderStroke(2.dp, colors.borderHighlight), CircleShape)
            )
        }

        Spacer(modifier = Modifier.height(10.dp))

        // Preset Swatches
        Text(
            text = "PRESET SWATCHES",
            color = colors.mutedText,
            fontSize = 9.sp,
            fontWeight = FontWeight.Bold,
            letterSpacing = 1.sp
        )
        Spacer(modifier = Modifier.height(6.dp))

        LazyRow(
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            modifier = Modifier.fillMaxWidth()
        ) {
            items(swatches) { hex ->
                val swatchColor = parseHexColor(hex, Color.White)
                val isSelected = selectedHex.equals(hex, ignoreCase = true)
                Box(
                    modifier = Modifier
                        .size(30.dp)
                        .clip(CircleShape)
                        .background(swatchColor)
                        .border(
                            BorderStroke(if (isSelected) 2.5.dp else 1.dp, if (isSelected) colors.accentBright else colors.borderSubtle),
                            CircleShape
                        )
                        .clickable {
                            onColorChanged(hex)
                        }
                        .testTag("swatch_${hex.removePrefix("#")}")
                )
            }
        }

        Spacer(modifier = Modifier.height(12.dp))

        // Hue Slider (0..360)
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Text(text = "Hue", color = colors.secondaryText, fontSize = 11.sp)
            Text(text = "${hue.toInt()}°", color = colors.mutedText, fontSize = 11.sp)
        }
        Slider(
            value = hue,
            onValueChange = { newHue ->
                hue = newHue
                updateColorFromHsv(hue, saturation, value)
            },
            valueRange = 0f..360f,
            colors = SliderDefaults.colors(
                thumbColor = colors.accentBright,
                activeTrackColor = colors.accent
            ),
            modifier = Modifier
                .height(36.dp)
                .testTag("slider_hue")
        )

        // Saturation Slider (0..1)
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Text(text = "Saturation", color = colors.secondaryText, fontSize = 11.sp)
            Text(text = "${(saturation * 100).toInt()}%", color = colors.mutedText, fontSize = 11.sp)
        }
        Slider(
            value = saturation,
            onValueChange = { newSat ->
                saturation = newSat
                updateColorFromHsv(hue, saturation, value)
            },
            valueRange = 0f..1f,
            modifier = Modifier
                .height(36.dp)
                .testTag("slider_saturation")
        )

        // Brightness / Value Slider (0..1)
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Text(text = "Brightness", color = colors.secondaryText, fontSize = 11.sp)
            Text(text = "${(value * 100).toInt()}%", color = colors.mutedText, fontSize = 11.sp)
        }
        Slider(
            value = value,
            onValueChange = { newVal ->
                value = newVal
                updateColorFromHsv(hue, saturation, value)
            },
            valueRange = 0f..1f,
            modifier = Modifier
                .height(36.dp)
                .testTag("slider_brightness")
        )

        // Optional Alpha Slider (0.2..1.0)
        if (allowAlpha && onAlphaChanged != null) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Text(text = "Alpha / Opacity", color = colors.secondaryText, fontSize = 11.sp)
                Text(text = "${(alphaValue * 100).toInt()}%", color = colors.mutedText, fontSize = 11.sp)
            }
            Slider(
                value = alphaValue,
                onValueChange = onAlphaChanged,
                valueRange = 0.2f..1.0f,
                modifier = Modifier
                    .height(36.dp)
                    .testTag("slider_alpha")
            )
        }
    }
}
