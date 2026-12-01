package com.example.panalsuite.ui.components

import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.TextFieldDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Outline
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import com.example.panalsuite.R
import kotlin.math.cos
import kotlin.math.hypot
import kotlin.math.sin
import kotlin.math.sqrt

// Lenguaje visual compartido por login y home:
// miel (hero), tinta marron (texto y botones) y hoja redondeada clara.
val HoneyLight = Color(0xFFFFC24D)
val HoneyDeep = Color(0xFFE89100)
val Ink = Color(0xFF2A1700)

val HoneyFieldShape = RoundedCornerShape(16.dp)
val HoneySheetShape = RoundedCornerShape(topStart = 32.dp, topEnd = 32.dp)

// Hexagono de punta hacia arriba, para el logo
object HexagonShape : Shape {
    override fun createOutline(
        size: Size,
        layoutDirection: LayoutDirection,
        density: Density
    ): Outline {
        val path = Path()
        hexagon(path, size.width / 2f, size.height / 2f, size.minDimension / 2f)
        return Outline.Generic(path)
    }
}

fun hexagon(path: Path, centerX: Float, centerY: Float, radius: Float) {
    for (i in 0 until 6) {
        val angle = Math.toRadians((60 * i - 90).toDouble())
        val x = centerX + radius * cos(angle).toFloat()
        val y = centerY + radius * sin(angle).toFloat()
        if (i == 0) path.moveTo(x, y) else path.lineTo(x, y)
    }
    path.close()
}

// Logo hexagonal. Si onClick es null no es clickeable (home); en el login abre el menu de pruebas.
@Composable
fun HexLogo(
    modifier: Modifier = Modifier,
    size: Dp = 92.dp,
    onClick: (() -> Unit)? = null
) {
    Box(
        modifier = modifier
            .size(size)
            .shadow(10.dp, HexagonShape, ambientColor = Ink, spotColor = Ink)
            .background(MaterialTheme.colorScheme.background)
            .then(if (onClick != null) Modifier.clickable(onClick = onClick) else Modifier),
        contentAlignment = Alignment.Center
    ) {
        Image(
            painter = painterResource(id = R.drawable.icon_bzzt),
            contentDescription = stringResource(R.string.app_name),
            modifier = Modifier.size(size * 0.59f)
        )
    }
}

// Panal dibujado con Canvas: se desvanece desde la esquina superior derecha
@Composable
fun HoneycombPattern(
    isVisible: Boolean,
    modifier: Modifier = Modifier
) {
    val alpha by animateFloatAsState(
        targetValue = if (isVisible) 1f else 0f,
        animationSpec = tween(900),
        label = "honeycomb_alpha"
    )

    Canvas(modifier = modifier.graphicsLayer { this.alpha = alpha }) {
        val radius = 30.dp.toPx()
        val cellWidth = sqrt(3f) * radius
        val rowStep = radius * 1.5f
        val outline = Stroke(width = 1.5.dp.toPx())
        val origin = Offset(size.width, 0f)
        val reach = size.width * 1.1f

        var row = 0
        var y = -radius
        while (y < size.height + radius) {
            val rowOffset = if (row % 2 == 0) 0f else cellWidth / 2f
            var column = 0
            var x = -cellWidth + rowOffset
            while (x < size.width + cellWidth) {
                val strength = (1f - hypot(x - origin.x, y - origin.y) / reach).coerceIn(0f, 1f)
                if (strength > 0.02f) {
                    val cell = Path().also { hexagon(it, x, y, radius) }
                    drawPath(cell, color = Ink.copy(alpha = 0.22f * strength), style = outline)
                    // Algunas celdas quedan rellenas, como si tuvieran miel
                    if ((row * 5 + column * 3) % 7 == 0) {
                        drawPath(cell, color = Color.White.copy(alpha = 0.28f * strength))
                    }
                }
                x += cellWidth
                column++
            }
            y += rowStep
            row++
        }
    }
}

// Campos rellenos y suaves, sin linea inferior (login y buscador del home)
@Composable
fun honeyFieldColors() = TextFieldDefaults.colors(
    focusedContainerColor = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.55f),
    unfocusedContainerColor = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.55f),
    focusedIndicatorColor = Color.Transparent,
    unfocusedIndicatorColor = Color.Transparent,
    disabledIndicatorColor = Color.Transparent,
    errorIndicatorColor = Color.Transparent,
    focusedLeadingIconColor = MaterialTheme.colorScheme.primary,
    unfocusedLeadingIconColor = MaterialTheme.colorScheme.onSurfaceVariant,
    focusedLabelColor = MaterialTheme.colorScheme.primary
)
