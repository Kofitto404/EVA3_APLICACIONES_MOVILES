package com.example.panalsuite.ui.login

import android.media.MediaPlayer
import android.os.Build
import android.widget.Toast
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.slideInVertically
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowForward
import androidx.compose.material.icons.rounded.*
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TextField
import androidx.compose.material3.TextFieldDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.focus.FocusDirection
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Outline
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.platform.LocalResources
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.input.VisualTransformation
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import coil.ImageLoader
import coil.compose.AsyncImage
import coil.decode.ImageDecoderDecoder
import com.example.panalsuite.R
import com.example.panalsuite.model.User
import com.example.panalsuite.repository.DemoData
import com.example.panalsuite.ui.components.WeatherCard
import com.example.panalsuite.ui.theme.PanalSuiteTheme
import kotlin.math.cos
import kotlin.math.hypot
import kotlin.math.sin
import kotlin.math.sqrt

// Paleta propia del login: miel (hero) y tinta marron (texto y boton)
private val HoneyLight = Color(0xFFFFC24D)
private val HoneyDeep = Color(0xFFE89100)
private val Ink = Color(0xFF2A1700)

private val FieldShape = RoundedCornerShape(16.dp)
private val SheetShape = RoundedCornerShape(topStart = 32.dp, topEnd = 32.dp)
private val HeroHeight = 280.dp

@Composable
fun LoginScreen(
    onLoginClick: (email: String, password: String) -> Unit,
    errorMessage: String? = null,
    testUsers: List<User> = emptyList(),
    testUsersError: String? = null,
    modifier: Modifier = Modifier
) {
    var email by rememberSaveable { mutableStateOf("") }
    var password by rememberSaveable { mutableStateOf("") }
    var isPasswordVisible by rememberSaveable { mutableStateOf(false) }
    var isContentVisible by remember { mutableStateOf(false) }
    var showTestMenu by rememberSaveable { mutableStateOf(false) }
    var showForgotPassword by rememberSaveable { mutableStateOf(false) }

    val context = LocalContext.current
    val resources = LocalResources.current

    LaunchedEffect(Unit) { isContentVisible = true }

    BoxWithConstraints(
        modifier = modifier
            .fillMaxSize()
            .background(HoneyDeep)
    ) {
        val sheetMinHeight = (maxHeight - HeroHeight).coerceAtLeast(0.dp)

        if (showTestMenu) {
            TestUsersDialog(
                users = testUsers,
                error = testUsersError,
                onUserSelected = { user ->
                    email = user.email
                    password = user.password
                    showTestMenu = false
                },
                onAutofill = {
                    val result = DemoData.load()
                    val message = if (result == null) {
                        resources.getString(R.string.debug_menu_autofill_already)
                    } else {
                        resources.getString(R.string.debug_menu_autofill_done, result.first, result.second)
                    }
                    Toast.makeText(context, message, Toast.LENGTH_SHORT).show()
                },
                onDismiss = { showTestMenu = false }
            )
        }
        if (showForgotPassword) {
            ForgotPasswordDialog(onDismiss = { showForgotPassword = false })
        }

        Column(
            modifier = Modifier
                .fillMaxSize()
                .imePadding()
                .verticalScroll(rememberScrollState())
        ) {
            LoginHero(
                isVisible = isContentVisible,
                onLogoClick = { showTestMenu = true }
            )

            RiseIn(isVisible = isContentVisible, delayMillis = 300) {
                LoginSheet(
                    email = email,
                    onEmailChange = { email = it },
                    password = password,
                    onPasswordChange = { password = it },
                    isPasswordVisible = isPasswordVisible,
                    onTogglePasswordVisibility = { isPasswordVisible = !isPasswordVisible },
                    onLoginClick = { onLoginClick(email, password) },
                    onForgotPasswordClick = { showForgotPassword = true },
                    errorMessage = errorMessage,
                    minHeight = sheetMinHeight
                )
            }
        }
    }
}

// La hoja del formulario sube desde abajo al abrir la pantalla
@Composable
private fun RiseIn(
    isVisible: Boolean,
    delayMillis: Int,
    content: @Composable () -> Unit
) {
    AnimatedVisibility(
        visible = isVisible,
        enter = fadeIn(tween(450, delayMillis)) +
                slideInVertically(
                    animationSpec = tween(550, delayMillis, FastOutSlowInEasing),
                    initialOffsetY = { it / 4 }
                )
    ) {
        content()
    }
}

@Composable
private fun LoginHero(
    isVisible: Boolean,
    onLogoClick: () -> Unit
) {
    Box(
        modifier = Modifier
            .fillMaxWidth()
            .height(HeroHeight)
            .background(Brush.verticalGradient(listOf(HoneyLight, HoneyDeep)))
    ) {
        HoneycombPattern(
            isVisible = isVisible,
            modifier = Modifier.fillMaxSize()
        )

        Column(
            modifier = Modifier
                .fillMaxSize()
                .statusBarsPadding()
                .padding(start = 28.dp, end = 28.dp, top = 24.dp)
        ) {
            HexLogo(onClick = onLogoClick)

            Spacer(modifier = Modifier.height(20.dp))

            Text(
                text = stringResource(R.string.app_name),
                style = MaterialTheme.typography.displaySmall,
                fontWeight = FontWeight.ExtraBold,
                letterSpacing = (-0.5).sp,
                color = Ink
            )

            Spacer(modifier = Modifier.height(4.dp))

            Text(
                text = stringResource(R.string.login_tagline),
                style = MaterialTheme.typography.bodyLarge,
                color = Ink.copy(alpha = 0.8f)
            )
        }
    }
}

// Hexagono de punta hacia arriba, para el logo
private object HexagonShape : Shape {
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

private fun hexagon(path: Path, centerX: Float, centerY: Float, radius: Float) {
    for (i in 0 until 6) {
        val angle = Math.toRadians((60 * i - 90).toDouble())
        val x = centerX + radius * cos(angle).toFloat()
        val y = centerY + radius * sin(angle).toFloat()
        if (i == 0) path.moveTo(x, y) else path.lineTo(x, y)
    }
    path.close()
}

// Tocar el logo abre el menu de pruebas (usuarios, autofill y clima)
@Composable
private fun HexLogo(onClick: () -> Unit) {
    Box(
        modifier = Modifier
            .size(92.dp)
            .shadow(10.dp, HexagonShape, ambientColor = Ink, spotColor = Ink)
            .background(MaterialTheme.colorScheme.background)
            .clickable(onClick = onClick),
        contentAlignment = Alignment.Center
    ) {
        Image(
            painter = painterResource(id = R.drawable.icon_bzzt),
            contentDescription = stringResource(R.string.app_name),
            modifier = Modifier.size(54.dp)
        )
    }
}

// Panal dibujado con Canvas: se desvanece desde la esquina superior derecha
@Composable
private fun HoneycombPattern(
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

@Composable
private fun LoginSheet(
    email: String,
    onEmailChange: (String) -> Unit,
    password: String,
    onPasswordChange: (String) -> Unit,
    isPasswordVisible: Boolean,
    onTogglePasswordVisibility: () -> Unit,
    onLoginClick: () -> Unit,
    onForgotPasswordClick: () -> Unit,
    errorMessage: String?,
    minHeight: androidx.compose.ui.unit.Dp
) {
    Surface(
        modifier = Modifier
            .fillMaxWidth()
            .heightIn(min = minHeight),
        shape = SheetShape,
        color = MaterialTheme.colorScheme.background
    ) {
        Column(horizontalAlignment = Alignment.CenterHorizontally) {
            Column(
                modifier = Modifier
                    .widthIn(max = 420.dp)
                    .fillMaxWidth()
                    .navigationBarsPadding()
                    .padding(start = 24.dp, end = 24.dp, top = 32.dp, bottom = 24.dp)
            ) {
                Text(
                    text = stringResource(R.string.login_title),
                    style = MaterialTheme.typography.headlineMedium,
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.onBackground
                )

                Spacer(modifier = Modifier.height(4.dp))

                Text(
                    text = stringResource(R.string.login_subtitle),
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )

                Spacer(modifier = Modifier.height(28.dp))

                EmailField(value = email, onValueChange = onEmailChange)

                Spacer(modifier = Modifier.height(14.dp))

                PasswordField(
                    value = password,
                    onValueChange = onPasswordChange,
                    isVisible = isPasswordVisible,
                    onToggleVisibility = onTogglePasswordVisibility,
                    onDone = onLoginClick
                )

                TextButton(
                    onClick = onForgotPasswordClick,
                    modifier = Modifier.align(Alignment.End)
                ) {
                    Text(
                        text = stringResource(R.string.login_forgot_password),
                        color = MaterialTheme.colorScheme.primary,
                        fontWeight = FontWeight.SemiBold
                    )
                }

                AnimatedVisibility(visible = errorMessage != null) {
                    ErrorBanner(
                        message = errorMessage.orEmpty(),
                        modifier = Modifier.padding(bottom = 12.dp)
                    )
                }

                LoginButton(onClick = onLoginClick)
            }
        }
    }
}

@Composable
private fun ErrorBanner(
    message: String,
    modifier: Modifier = Modifier
) {
    Row(
        modifier = modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(12.dp))
            .background(MaterialTheme.colorScheme.errorContainer)
            .padding(horizontal = 14.dp, vertical = 12.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        Icon(
            imageVector = Icons.Rounded.ErrorOutline,
            contentDescription = null,
            tint = MaterialTheme.colorScheme.error
        )
        Text(
            text = message,
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onErrorContainer
        )
    }
}

@Composable
private fun fieldColors() = TextFieldDefaults.colors(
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

@Composable
private fun EmailField(
    value: String,
    onValueChange: (String) -> Unit
) {
    val focusManager = LocalFocusManager.current

    TextField(
        value = value,
        onValueChange = onValueChange,
        modifier = Modifier.fillMaxWidth(),
        label = { Text(text = stringResource(R.string.login_email_label)) },
        leadingIcon = { Icon(imageVector = Icons.Rounded.Email, contentDescription = null) },
        singleLine = true,
        shape = FieldShape,
        colors = fieldColors(),
        keyboardOptions = KeyboardOptions(
            keyboardType = KeyboardType.Email,
            imeAction = ImeAction.Next
        ),
        keyboardActions = KeyboardActions(
            onNext = { focusManager.moveFocus(FocusDirection.Down) }
        )
    )
}

@Composable
private fun PasswordField(
    value: String,
    onValueChange: (String) -> Unit,
    isVisible: Boolean,
    onToggleVisibility: () -> Unit,
    onDone: () -> Unit
) {
    val focusManager = LocalFocusManager.current

    TextField(
        value = value,
        onValueChange = onValueChange,
        modifier = Modifier.fillMaxWidth(),
        label = { Text(text = stringResource(R.string.login_password_label)) },
        leadingIcon = { Icon(imageVector = Icons.Rounded.Lock, contentDescription = null) },
        trailingIcon = {
            IconButton(onClick = onToggleVisibility) {
                AnimatedContent(targetState = isVisible, label = "password_visibility_icon") { visible ->
                    Icon(
                        imageVector = if (visible) Icons.Rounded.VisibilityOff else Icons.Rounded.Visibility,
                        contentDescription = stringResource(
                            if (visible) R.string.login_hide_password else R.string.login_show_password
                        )
                    )
                }
            }
        },
        visualTransformation = if (isVisible) VisualTransformation.None else PasswordVisualTransformation(),
        singleLine = true,
        shape = FieldShape,
        colors = fieldColors(),
        keyboardOptions = KeyboardOptions(
            keyboardType = KeyboardType.Password,
            imeAction = ImeAction.Done
        ),
        keyboardActions = KeyboardActions(
            onDone = {
                focusManager.clearFocus()
                onDone()
            }
        )
    )
}

@Composable
private fun LoginButton(onClick: () -> Unit) {
    val interactionSource = remember { MutableInteractionSource() }
    val isPressed by interactionSource.collectIsPressedAsState()
    val scale by animateFloatAsState(
        targetValue = if (isPressed) 0.96f else 1f,
        animationSpec = spring(dampingRatio = Spring.DampingRatioMediumBouncy),
        label = "login_button_scale"
    )

    Button(
        onClick = onClick,
        modifier = Modifier
            .fillMaxWidth()
            .height(56.dp)
            .graphicsLayer {
                scaleX = scale
                scaleY = scale
            },
        shape = RoundedCornerShape(28.dp),
        colors = ButtonDefaults.buttonColors(
            containerColor = Ink,
            contentColor = HoneyLight
        ),
        interactionSource = interactionSource
    ) {
        Text(
            text = stringResource(R.string.login_button),
            style = MaterialTheme.typography.titleMedium,
            fontWeight = FontWeight.SemiBold
        )
        Spacer(modifier = Modifier.size(8.dp))
        Icon(
            imageVector = Icons.AutoMirrored.Rounded.ArrowForward,
            contentDescription = null
        )
    }
}

@Composable
private fun TestUsersDialog(
    users: List<User>,
    error: String?,
    onUserSelected: (User) -> Unit,
    onAutofill: () -> Unit,
    onDismiss: () -> Unit
) {
    // El clima (API externa) se carga solo cuando el usuario abre esta opcion
    var showWeather by rememberSaveable { mutableStateOf(false) }

    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = MaterialTheme.colorScheme.surface,
        icon = {
            Icon(
                imageVector = Icons.Rounded.BugReport,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.primary
            )
        },
        title = { Text(text = stringResource(R.string.debug_menu_title)) },
        text = {
            Column(modifier = Modifier.verticalScroll(rememberScrollState())) {
                TextButton(
                    onClick = { showWeather = !showWeather },
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Cloud,
                        contentDescription = null,
                        modifier = Modifier.size(20.dp)
                    )
                    Spacer(modifier = Modifier.width(8.dp))
                    Text(
                        text = stringResource(
                            if (showWeather) R.string.debug_menu_weather_hide
                            else R.string.debug_menu_weather_show
                        ),
                        modifier = Modifier.weight(1f),
                        style = MaterialTheme.typography.titleSmall
                    )
                }
                AnimatedVisibility(visible = showWeather) {
                    WeatherCard(modifier = Modifier.padding(vertical = 8.dp))
                }
                if (users.isEmpty()) {
                    Text(
                        text = error ?: "No se cargo ningun usuario (users.json vacio o no encontrado)",
                        color = MaterialTheme.colorScheme.error,
                        style = MaterialTheme.typography.bodySmall
                    )
                }
                users.forEach { user ->
                    TextButton(
                        onClick = { onUserSelected(user) },
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Text(
                            text = "#${user.idUser} | ${user.role} | ${user.name}",
                            modifier = Modifier.fillMaxWidth(),
                            style = MaterialTheme.typography.titleSmall
                        )
                    }
                }
            }
        },
        confirmButton = {
            TextButton(onClick = onDismiss) {
                Text(text = stringResource(R.string.debug_menu_close))
            }
        },
        dismissButton = {
            TextButton(onClick = onAutofill) {
                Text(text = stringResource(R.string.debug_menu_autofill))
            }
        }
    )
}

@Composable
private fun ForgotPasswordDialog(onDismiss: () -> Unit) {
    val context = LocalContext.current

    DisposableEffect(Unit) {
        val mediaPlayer = MediaPlayer.create(context, R.raw.risa).apply {
            start()
        }

        onDispose {
            mediaPlayer.stop()
            mediaPlayer.release()
        }
    }

    val imageLoader = remember {
        ImageLoader.Builder(context)
            .components {
                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.P) {
                    add(ImageDecoderDecoder.Factory())
                } else {
                    add(coil.decode.GifDecoder.Factory())
                }
            }
            .build()
    }

    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = MaterialTheme.colorScheme.surface,
        text = {
            AsyncImage(
                model = R.drawable.gato,
                imageLoader = imageLoader,
                contentDescription = null,
                modifier = Modifier.fillMaxWidth(),
                contentScale = ContentScale.Fit
            )
        },
        confirmButton = {
            TextButton(onClick = onDismiss) {
                Text(text = stringResource(R.string.debug_menu_close))
            }
        }
    )
}

@Preview(showBackground = true)
@Composable
private fun LoginScreenPreview() {
    PanalSuiteTheme {
        LoginScreen(onLoginClick = { _, _ -> })
    }
}