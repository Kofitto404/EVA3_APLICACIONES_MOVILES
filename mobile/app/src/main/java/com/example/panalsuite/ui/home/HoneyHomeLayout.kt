package com.example.panalsuite.ui.home

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.slideInVertically
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Menu
import androidx.compose.material.icons.rounded.Notifications
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.panalsuite.R
import com.example.panalsuite.ui.components.HexLogo
import com.example.panalsuite.ui.components.HoneyDeep
import com.example.panalsuite.ui.components.HoneyLight
import com.example.panalsuite.ui.components.HoneySheetShape
import com.example.panalsuite.ui.components.HoneycombPattern
import com.example.panalsuite.ui.components.Ink

/**
 * Estructura comun de las pantallas "home" de cada rol, con el mismo lenguaje del login:
 * un hero miel con panal arriba y una hoja redondeada que sube desde abajo con el contenido.
 * Todo hace scroll junto, asi el hero se va con el contenido.
 */
@Composable
internal fun HoneyHomeLayout(
    name: String,
    role: String,
    onMenuClick: () -> Unit,
    modifier: Modifier = Modifier,
    bottomPadding: Dp = 16.dp,
    content: @Composable ColumnScope.() -> Unit
) {
    var isVisible by remember { mutableStateOf(false) }
    var heroHeightPx by remember { mutableIntStateOf(0) }
    val density = LocalDensity.current

    LaunchedEffect(Unit) { isVisible = true }

    BoxWithConstraints(
        modifier = modifier
            .fillMaxSize()
            .background(HoneyDeep)
    ) {
        // La hoja siempre llega hasta abajo, aunque tenga poco contenido
        val sheetMinHeight = (maxHeight - with(density) { heroHeightPx.toDp() }).coerceAtLeast(0.dp)

        Column(
            modifier = Modifier
                .fillMaxSize()
                .verticalScroll(rememberScrollState())
        ) {
            HomeHero(
                name = name,
                role = role,
                isVisible = isVisible,
                onMenuClick = onMenuClick,
                modifier = Modifier.onSizeChanged { heroHeightPx = it.height }
            )

            AnimatedVisibility(
                visible = isVisible,
                enter = fadeIn(tween(450, 150)) +
                        slideInVertically(
                            animationSpec = tween(550, 150, FastOutSlowInEasing),
                            initialOffsetY = { it / 6 }
                        )
            ) {
                Surface(
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(min = sheetMinHeight),
                    shape = HoneySheetShape,
                    color = MaterialTheme.colorScheme.background
                ) {
                    Column(
                        modifier = Modifier.padding(
                            start = 20.dp,
                            top = 24.dp,
                            end = 20.dp,
                            bottom = bottomPadding
                        ),
                        verticalArrangement = Arrangement.spacedBy(20.dp),
                        content = content
                    )
                }
            }
        }
    }
}

@Composable
private fun HomeHero(
    name: String,
    role: String,
    isVisible: Boolean,
    onMenuClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    Box(
        modifier = modifier
            .fillMaxWidth()
            .background(Brush.verticalGradient(listOf(HoneyLight, HoneyDeep)))
    ) {
        HoneycombPattern(
            isVisible = isVisible,
            modifier = Modifier.matchParentSize()
        )

        Column(
            modifier = Modifier
                .fillMaxWidth()
                .statusBarsPadding()
                .padding(start = 16.dp, end = 16.dp, top = 8.dp, bottom = 28.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically
            ) {
                HeroIconButton(
                    icon = Icons.Rounded.Menu,
                    contentDescription = stringResource(R.string.home_open_menu),
                    onClick = onMenuClick
                )
                Spacer(modifier = Modifier.weight(1f))
                HeroIconButton(
                    icon = Icons.Rounded.Notifications,
                    contentDescription = stringResource(R.string.drawer_notifications),
                    onClick = { /* TODO: notificaciones */ }
                )
            }

            Spacer(modifier = Modifier.height(16.dp))

            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 8.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(16.dp)
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = stringResource(R.string.home_greeting, name),
                        style = MaterialTheme.typography.headlineMedium,
                        fontWeight = FontWeight.ExtraBold,
                        letterSpacing = (-0.5).sp,
                        color = Ink,
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis
                    )
                    Spacer(modifier = Modifier.height(10.dp))
                    RoleChip(text = stringResource(R.string.home_greeting_subtitle, role))
                }
                HexLogo(size = 76.dp)
            }
        }
    }
}

// Boton circular translucido, como las celdas rellenas del panal
@Composable
private fun HeroIconButton(
    icon: ImageVector,
    contentDescription: String,
    onClick: () -> Unit
) {
    IconButton(
        onClick = onClick,
        modifier = Modifier
            .size(44.dp)
            .background(Color.White.copy(alpha = 0.28f), CircleShape)
    ) {
        Icon(
            imageVector = icon,
            contentDescription = contentDescription,
            tint = Ink
        )
    }
}

// Pildora tinta con texto miel: misma pareja de colores que el boton del login
@Composable
private fun RoleChip(text: String) {
    Surface(
        shape = RoundedCornerShape(50),
        color = Ink
    ) {
        Text(
            text = text,
            modifier = Modifier.padding(horizontal = 14.dp, vertical = 5.dp),
            style = MaterialTheme.typography.labelLarge,
            fontWeight = FontWeight.SemiBold,
            color = HoneyLight
        )
    }
}
