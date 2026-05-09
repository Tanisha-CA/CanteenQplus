package com.canteenqplus.activities

import android.content.Intent
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.viewModels
import androidx.compose.animation.*
import androidx.compose.animation.core.*
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.canteenqplus.models.ShopType
import com.canteenqplus.models.TokenModel
import com.canteenqplus.ui.theme.*
import com.canteenqplus.utils.LocalNotificationHelper
import com.canteenqplus.utils.formatWaitTime
import com.canteenqplus.viewmodels.QueueViewModel
import com.canteenqplus.viewmodels.UiState

class QueueActivity : ComponentActivity() {
    private val queueViewModel: QueueViewModel by viewModels()

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        val shopTypeName = intent.getStringExtra("shopType") ?: ShopType.CANTEEN.name
        val shopType = ShopType.valueOf(shopTypeName)

        queueViewModel.startObserving(shopType)

        setContent {
            CanteenQPlusTheme(darkTheme = false) {
                val tokenGenState by queueViewModel.tokenGenState.collectAsState()
                val userToken by queueViewModel.userToken.collectAsState()
                val shopQueue by queueViewModel.shopQueue.collectAsState()
                val tokensAhead by queueViewModel.tokensAhead.collectAsState()
                val estimatedWait by queueViewModel.estimatedWaitSeconds.collectAsState()
                val context = LocalContext.current

                // Notification side-effects
                LaunchedEffect(tokensAhead) {
                    if (userToken != null) {
                        when (tokensAhead) {
                            3 -> LocalNotificationHelper.triggerNearNotification(context, 3)
                            2 -> LocalNotificationHelper.triggerNearNotification(context, 2)
                            1 -> LocalNotificationHelper.triggerNearNotification(context, 1)
                            0 -> LocalNotificationHelper.triggerNowNotification(
                                context, userToken!!.formattedToken())
                        }
                    }
                }

                LaunchedEffect(tokenGenState) {
                    if (tokenGenState is UiState.Error) {
                        // Show error via toast handled in composable
                        queueViewModel.resetState()
                    }
                }

                QueueScreen(
                    shopType = shopType,
                    userToken = userToken,
                    currentToken = shopQueue.currentToken,
                    tokensAhead = tokensAhead,
                    estimatedWaitSeconds = estimatedWait,
                    progress = queueViewModel.queueProgress(),
                    isLoading = tokenGenState is UiState.Loading,
                    errorMessage = (tokenGenState as? UiState.Error)?.message,
                    onGenerateToken = { extraInfo -> queueViewModel.generateToken(shopType, extraInfo) },
                    onBack = { finish() }
                )
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun QueueScreen(
    shopType: ShopType,
    userToken: TokenModel?,
    currentToken: Int,
    tokensAhead: Int,
    estimatedWaitSeconds: Int,
    progress: Float,
    isLoading: Boolean,
    errorMessage: String?,
    onGenerateToken: (String) -> Unit,
    onBack: () -> Unit
) {
    var showExtraDialog by remember { mutableStateOf(false) }

    Scaffold(
        topBar = {
            TopAppBar(
                title = {
                    Text(shopType.displayName,
                        fontWeight = FontWeight.Bold, color = DarkBrown)
                },
                navigationIcon = {
                    IconButton(onClick = onBack) {
                        Icon(Icons.Default.ArrowBack, null, tint = DarkBrown)
                    }
                },
                colors = TopAppBarDefaults.topAppBarColors(containerColor = Cream)
            )
        },
        containerColor = MaterialTheme.colorScheme.background
    ) { padding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(padding)
                .verticalScroll(rememberScrollState())
                .padding(20.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            if (userToken == null) {
                // ── No token yet ──────────────────────────────────────────────
                NoTokenSection(
                    shopType = shopType,
                    currentToken = currentToken,
                    isLoading = isLoading,
                    errorMessage = errorMessage,
                    onGetToken = { showExtraDialog = true }
                )
            } else {
                // ── Token assigned ────────────────────────────────────────────
                TokenAssignedSection(
                    token = userToken,
                    currentToken = currentToken,
                    tokensAhead = tokensAhead,
                    estimatedWaitSeconds = estimatedWaitSeconds,
                    progress = progress
                )
            }
        }
    }

    // Extra info dialog (pre-order / print pages)
    if (showExtraDialog) {
        ExtraInfoDialog(
            shopType = shopType,
            onConfirm = { info ->
                showExtraDialog = false
                onGenerateToken(info)
            },
            onDismiss = { showExtraDialog = false }
        )
    }
}

@Composable
fun NoTokenSection(
    shopType: ShopType,
    currentToken: Int,
    isLoading: Boolean,
    errorMessage: String?,
    onGetToken: () -> Unit
) {
    Spacer(modifier = Modifier.height(32.dp))

    // Queue status
    Card(
        modifier = Modifier.fillMaxWidth(),
        colors = CardDefaults.cardColors(containerColor = OrangeContainer),
        shape = MaterialTheme.shapes.large
    ) {
        Column(
            modifier = Modifier.padding(24.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Text("Current Serving", style = MaterialTheme.typography.bodyMedium, color = LightBrown)
            Spacer(modifier = Modifier.height(8.dp))
            AnimatedCounter(target = currentToken, prefix = shopType.prefix)
        }
    }

    Spacer(modifier = Modifier.height(40.dp))

    // Get token prompt
    Box(
        modifier = Modifier
            .size(140.dp)
            .background(
                Brush.radialGradient(listOf(OrangeLight, OrangePrimary)),
                MaterialTheme.shapes.extraLarge
            ),
        contentAlignment = Alignment.Center
    ) {
        Text(if (shopType == ShopType.CANTEEN) "🍔" else "🖨️", fontSize = 52.sp)
    }

    Spacer(modifier = Modifier.height(24.dp))

    Text("You don't have a token yet",
        style = MaterialTheme.typography.titleMedium,
        fontWeight = FontWeight.SemiBold,
        color = DarkBrown)

    Text("Tap below to join the queue",
        style = MaterialTheme.typography.bodyMedium,
        color = LightBrown,
        modifier = Modifier.padding(top = 4.dp))

    errorMessage?.let {
        Spacer(modifier = Modifier.height(12.dp))
        Text(it, color = MaterialTheme.colorScheme.error,
            style = MaterialTheme.typography.bodySmall, textAlign = TextAlign.Center)
    }

    Spacer(modifier = Modifier.height(32.dp))

    Button(
        onClick = onGetToken,
        modifier = Modifier.fillMaxWidth().height(56.dp),
        enabled = !isLoading,
        colors = ButtonDefaults.buttonColors(containerColor = OrangePrimary),
        shape = MaterialTheme.shapes.medium
    ) {
        if (isLoading) {
            CircularProgressIndicator(modifier = Modifier.size(22.dp),
                color = MaterialTheme.colorScheme.onPrimary, strokeWidth = 2.dp)
        } else {
            Icon(Icons.Default.ConfirmationNumber, null,
                modifier = Modifier.size(20.dp))
            Spacer(modifier = Modifier.width(8.dp))
            Text("Get My Token", style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.Bold)
        }
    }
}

@Composable
fun TokenAssignedSection(
    token: TokenModel,
    currentToken: Int,
    tokensAhead: Int,
    estimatedWaitSeconds: Int,
    progress: Float
) {
    // Big token display
    Card(
        modifier = Modifier.fillMaxWidth(),
        colors = CardDefaults.cardColors(
            containerColor = if (tokensAhead == 0) SuccessGreen.copy(alpha = 0.15f)
            else OrangeContainer
        ),
        shape = MaterialTheme.shapes.large
    ) {
        Column(
            modifier = Modifier.padding(24.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Text("Your Token", style = MaterialTheme.typography.bodyMedium, color = LightBrown)
            Spacer(modifier = Modifier.height(8.dp))

            // Pulsing token
            val pulse = rememberInfiniteTransition(label = "pulse")
            val scale by pulse.animateFloat(
                initialValue = 1f, targetValue = if (tokensAhead == 0) 1.08f else 1f,
                animationSpec = infiniteRepeatable(tween(700), RepeatMode.Reverse),
                label = "tokenScale"
            )

            Box(
                modifier = Modifier
                    .size((120 * scale).dp)
                    .background(
                        if (tokensAhead == 0) SuccessGreen else OrangePrimary,
                        MaterialTheme.shapes.extraLarge
                    ),
                contentAlignment = Alignment.Center
            ) {
                Text(
                    text = token.formattedToken(),
                    fontSize = 40.sp,
                    fontWeight = FontWeight.ExtraBold,
                    color = MaterialTheme.colorScheme.onPrimary
                )
            }

            if (tokensAhead == 0) {
                Spacer(modifier = Modifier.height(12.dp))
                Text("🎉 YOUR TURN NOW!", style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.ExtraBold, color = SuccessGreen)
            }
        }
    }

    Spacer(modifier = Modifier.height(20.dp))

    // Queue stats row
    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceEvenly) {
        StatCard("Now Serving", "${ShopType.valueOf(token.shopType).prefix}$currentToken",
            Icons.Default.PlayCircle)
        StatCard("Ahead of You", "$tokensAhead", Icons.Default.PeopleAlt)
        StatCard("Est. Wait", estimatedWaitSeconds.formatWaitTime(), Icons.Default.Timer)
    }

    Spacer(modifier = Modifier.height(20.dp))

    // Animated progress bar
    Card(
        modifier = Modifier.fillMaxWidth(),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        shape = MaterialTheme.shapes.medium,
        elevation = CardDefaults.cardElevation(2.dp)
    ) {
        Column(modifier = Modifier.padding(16.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Text("Queue Progress", style = MaterialTheme.typography.bodyMedium,
                    color = LightBrown)
                Text("${(progress * 100).toInt()}%",
                    style = MaterialTheme.typography.bodyMedium,
                    color = OrangePrimary, fontWeight = FontWeight.Bold)
            }
            Spacer(modifier = Modifier.height(8.dp))

            val animatedProgress by animateFloatAsState(
                targetValue = progress,
                animationSpec = tween(800, easing = EaseInOutCubic),
                label = "queueProgress"
            )

            LinearProgressIndicator(
                progress = { animatedProgress },
                modifier = Modifier.fillMaxWidth().height(12.dp).clip(MaterialTheme.shapes.small),
                color = if (tokensAhead == 0) SuccessGreen else OrangePrimary,
                trackColor = OrangeContainer,
                strokeCap = StrokeCap.Round
            )
        }
    }

    Spacer(modifier = Modifier.height(16.dp))

    // Token details
    if (token.extraInfo.isNotBlank()) {
        Card(
            modifier = Modifier.fillMaxWidth(),
            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant),
            shape = MaterialTheme.shapes.medium
        ) {
            Row(modifier = Modifier.padding(16.dp), verticalAlignment = Alignment.CenterVertically) {
                Icon(Icons.Default.Info, null, tint = OrangePrimary)
                Spacer(modifier = Modifier.width(12.dp))
                Column {
                    Text("Order Details", style = MaterialTheme.typography.labelMedium,
                        color = LightBrown)
                    Text(token.extraInfo, style = MaterialTheme.typography.bodyMedium,
                        color = DarkBrown)
                }
            }
        }
    }
}

@Composable
fun StatCard(label: String, value: String, icon: androidx.compose.ui.graphics.vector.ImageVector) {
    Card(
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        shape = MaterialTheme.shapes.medium,
        elevation = CardDefaults.cardElevation(2.dp),
        modifier = Modifier.width(100.dp)
    ) {
        Column(
            modifier = Modifier.padding(12.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Icon(icon, null, tint = OrangePrimary, modifier = Modifier.size(20.dp))
            Spacer(modifier = Modifier.height(4.dp))
            Text(value, style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.Bold, color = DarkBrown)
            Text(label, style = MaterialTheme.typography.labelSmall,
                color = LightBrown, textAlign = TextAlign.Center)
        }
    }
}

@Composable
fun AnimatedCounter(target: Int, prefix: String) {
    val animValue by animateIntAsState(
        targetValue = target,
        animationSpec = tween(600, easing = EaseOutBounce),
        label = "counter"
    )
    Text(
        text = if (animValue == 0) "—" else "$prefix$animValue",
        style = MaterialTheme.typography.headlineLarge,
        fontWeight = FontWeight.ExtraBold,
        color = OrangePrimary
    )
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ExtraInfoDialog(
    shopType: ShopType,
    onConfirm: (String) -> Unit,
    onDismiss: () -> Unit
) {
    var pages by remember { mutableStateOf("1") }
    var copies by remember { mutableStateOf("1") }
    var colorPrint by remember { mutableStateOf(false) }
    var preOrder by remember { mutableStateOf("") }

    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = Cream,
        shape = MaterialTheme.shapes.large,
        title = {
            Text(
                if (shopType == ShopType.CANTEEN) "Pre-order (Optional)" else "Print Details",
                fontWeight = FontWeight.Bold, color = DarkBrown
            )
        },
        text = {
            Column {
                if (shopType == ShopType.CANTEEN) {
                    Text("What would you like to order?",
                        style = MaterialTheme.typography.bodyMedium, color = LightBrown)
                    Spacer(modifier = Modifier.height(12.dp))
                    OutlinedTextField(
                        value = preOrder,
                        onValueChange = { preOrder = it },
                        label = { Text("e.g. 2x Biriyani, 1x Tea") },
                        modifier = Modifier.fillMaxWidth(),
                        colors = warmTextFieldColors(),
                        shape = MaterialTheme.shapes.medium,
                        maxLines = 3
                    )
                } else {
                    // Print details
                    Text("Enter your print requirements:",
                        style = MaterialTheme.typography.bodyMedium, color = LightBrown)
                    Spacer(modifier = Modifier.height(12.dp))

                    Row(modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        OutlinedTextField(
                            value = pages, onValueChange = { pages = it.filter { c -> c.isDigit() } },
                            label = { Text("Pages") }, modifier = Modifier.weight(1f),
                            colors = warmTextFieldColors(), shape = MaterialTheme.shapes.medium
                        )
                        OutlinedTextField(
                            value = copies, onValueChange = { copies = it.filter { c -> c.isDigit() } },
                            label = { Text("Copies") }, modifier = Modifier.weight(1f),
                            colors = warmTextFieldColors(), shape = MaterialTheme.shapes.medium
                        )
                    }

                    Spacer(modifier = Modifier.height(12.dp))

                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Checkbox(
                            checked = colorPrint, onCheckedChange = { colorPrint = it },
                            colors = CheckboxDefaults.colors(checkedColor = OrangePrimary)
                        )
                        Text("Color Print", color = DarkBrown,
                            style = MaterialTheme.typography.bodyMedium)
                    }

                    val totalPages = (pages.toIntOrNull() ?: 1) * (copies.toIntOrNull() ?: 1)
                    val cost = if (colorPrint) totalPages * 5 else totalPages * 1
                    Text("Total pages: $totalPages • Est. cost: ₹$cost",
                        style = MaterialTheme.typography.bodySmall, color = LightBrown)
                }
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    val info = if (shopType == ShopType.CANTEEN) preOrder
                    else "Pages: ${pages.toIntOrNull() ?: 1}, " +
                            "Copies: ${copies.toIntOrNull() ?: 1}, " +
                            "Color: $colorPrint"
                    onConfirm(info)
                },
                colors = ButtonDefaults.buttonColors(containerColor = OrangePrimary),
                shape = MaterialTheme.shapes.medium
            ) {
                Text("Get Token", fontWeight = FontWeight.Bold)
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text("Skip", color = LightBrown)
            }
        }
    )
}
