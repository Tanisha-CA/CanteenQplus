package com.canteenqplus.activities

import android.content.Intent
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.viewModels
import androidx.compose.foundation.background
import androidx.compose.ui.draw.clip
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.canteenqplus.models.ShopType
import com.canteenqplus.models.TokenModel
import com.canteenqplus.models.TokenStatus
import com.canteenqplus.ui.theme.*
import com.canteenqplus.utils.toast
import com.canteenqplus.viewmodels.AdminViewModel
import com.canteenqplus.viewmodels.AuthViewModel
import com.canteenqplus.viewmodels.UiState

// ═══════════════════════════════════════════════════════════════════════════════
// AdminLoginActivity
// ═══════════════════════════════════════════════════════════════════════════════

class AdminLoginActivity : ComponentActivity() {
    private val authViewModel: AuthViewModel by viewModels()

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContent {
            CanteenQPlusTheme(darkTheme = false) {
                val state by authViewModel.authState.collectAsState()

                LaunchedEffect(state) {
                    when (state) {
                        is UiState.Success -> {
                            startActivity(Intent(this@AdminLoginActivity,
                                AdminDashboardActivity::class.java))
                            finish()
                        }
                        is UiState.Error -> {
                            toast((state as UiState.Error).message)
                            authViewModel.resetState()
                        }
                        else -> {}
                    }
                }

                AdminLoginScreen(
                    isLoading = state is UiState.Loading,
                    onLogin = { email, password -> authViewModel.login(email, password) },
                    onBack = { finish() }
                )
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun AdminLoginScreen(
    isLoading: Boolean,
    onLogin: (String, String) -> Unit,
    onBack: () -> Unit
) {
    var email by remember { mutableStateOf("") }
    var password by remember { mutableStateOf("") }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(Brush.verticalGradient(listOf(DarkBrown, LightBrown, Beige)))
    ) {
        Column(
            modifier = Modifier.fillMaxSize().padding(28.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.Center
        ) {
            IconButton(onClick = onBack, modifier = Modifier.align(Alignment.Start)) {
                Icon(Icons.Default.ArrowBack, null, tint = Cream)
            }

            Spacer(modifier = Modifier.height(16.dp))

            // Admin icon
            Box(
                modifier = Modifier
                    .size(90.dp)
                    .background(OrangePrimary, MaterialTheme.shapes.extraLarge),
                contentAlignment = Alignment.Center
            ) {
                Icon(Icons.Default.AdminPanelSettings, null,
                    tint = MaterialTheme.colorScheme.onPrimary,
                    modifier = Modifier.size(48.dp))
            }

            Spacer(modifier = Modifier.height(20.dp))

            Text("Admin Panel", style = MaterialTheme.typography.headlineMedium,
                fontWeight = FontWeight.ExtraBold, color = Cream)

            Text("CanteenQ+ Management", style = MaterialTheme.typography.bodyMedium,
                color = Beige.copy(alpha = 0.7f))

            Spacer(modifier = Modifier.height(40.dp))

            OutlinedTextField(
                value = email, onValueChange = { email = it },
                label = { Text("Admin Email", color = Beige) },
                leadingIcon = { Icon(Icons.Default.Email, null, tint = OrangeLight) },
                singleLine = true,
                modifier = Modifier.fillMaxWidth(),
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Email,
                    imeAction = ImeAction.Next),
                colors = OutlinedTextFieldDefaults.colors(
                    focusedBorderColor = OrangeLight,
                    unfocusedBorderColor = LightBrown,
                    focusedLabelColor = OrangeLight,
                    cursorColor = OrangeLight,
                    focusedTextColor = Cream,
                    unfocusedTextColor = Cream
                ),
                shape = MaterialTheme.shapes.medium
            )

            Spacer(modifier = Modifier.height(16.dp))

            OutlinedTextField(
                value = password, onValueChange = { password = it },
                label = { Text("Password", color = Beige) },
                leadingIcon = { Icon(Icons.Default.Lock, null, tint = OrangeLight) },
                visualTransformation = PasswordVisualTransformation(),
                singleLine = true,
                modifier = Modifier.fillMaxWidth(),
                keyboardOptions = KeyboardOptions(imeAction = ImeAction.Done),
                colors = OutlinedTextFieldDefaults.colors(
                    focusedBorderColor = OrangeLight,
                    unfocusedBorderColor = LightBrown,
                    focusedLabelColor = OrangeLight,
                    cursorColor = OrangeLight,
                    focusedTextColor = Cream,
                    unfocusedTextColor = Cream
                ),
                shape = MaterialTheme.shapes.medium
            )

            Spacer(modifier = Modifier.height(28.dp))

            Button(
                onClick = { onLogin(email, password) },
                modifier = Modifier.fillMaxWidth().height(52.dp),
                enabled = !isLoading,
                colors = ButtonDefaults.buttonColors(containerColor = OrangePrimary),
                shape = MaterialTheme.shapes.medium
            ) {
                if (isLoading) {
                    CircularProgressIndicator(modifier = Modifier.size(20.dp),
                        color = Cream, strokeWidth = 2.dp)
                } else {
                    Text("Sign In as Admin", fontWeight = FontWeight.Bold,
                        style = MaterialTheme.typography.titleMedium)
                }
            }
        }
    }
}

// ═══════════════════════════════════════════════════════════════════════════════
// AdminDashboardActivity
// ═══════════════════════════════════════════════════════════════════════════════

class AdminDashboardActivity : ComponentActivity() {
    private val adminViewModel: AdminViewModel by viewModels()
    private val authViewModel: AuthViewModel by viewModels()

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContent {
            CanteenQPlusTheme(darkTheme = false) {
                var selectedShop by remember { mutableStateOf(ShopType.CANTEEN) }
                val queueList by adminViewModel.waitingQueue.collectAsState()
                val shopQueue by adminViewModel.shopQueue.collectAsState()
                val actionState by adminViewModel.actionState.collectAsState()

                LaunchedEffect(selectedShop) {
                    adminViewModel.startObserving(selectedShop)
                }

                LaunchedEffect(actionState) {
                    when (actionState) {
                        is UiState.Success -> {
                            toast((actionState as UiState.Success<String>).data)
                            adminViewModel.resetActionState()
                        }
                        is UiState.Error -> {
                            toast((actionState as UiState.Error).message)
                            adminViewModel.resetActionState()
                        }
                        else -> {}
                    }
                }

                AdminDashboard(
                    selectedShop = selectedShop,
                    currentToken = shopQueue.currentToken,
                    queueList = queueList,
                    isLoading = actionState is UiState.Loading,
                    onShopChange = { selectedShop = it },
                    onNextToken = { adminViewModel.advanceToken() },
                    onMarkCompleted = { adminViewModel.markCompleted(it) },
                    onResetQueue = { adminViewModel.resetQueue() },
                    onLogout = {
                        authViewModel.logout()
                        startActivity(Intent(this, LoginActivity::class.java)
                            .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TASK))
                        finish()
                    }
                )
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun AdminDashboard(
    selectedShop: ShopType,
    currentToken: Int,
    queueList: List<TokenModel>,
    isLoading: Boolean,
    onShopChange: (ShopType) -> Unit,
    onNextToken: () -> Unit,
    onMarkCompleted: (String) -> Unit,
    onResetQueue: () -> Unit,
    onLogout: () -> Unit
) {
    var showResetDialog by remember { mutableStateOf(false) }

    Scaffold(
        topBar = {
            TopAppBar(
                title = {
                    Text("Admin Dashboard", fontWeight = FontWeight.Bold, color = DarkBrown)
                },
                actions = {
                    IconButton(onClick = onLogout) {
                        Icon(Icons.Default.Logout, null, tint = LightBrown)
                    }
                },
                colors = TopAppBarDefaults.topAppBarColors(containerColor = Cream)
            )
        },
        containerColor = MaterialTheme.colorScheme.background
    ) { padding ->

        Column(
            modifier = Modifier.fillMaxSize().padding(padding).padding(16.dp)
        ) {
            // Shop selector tabs
            TabRow(
                selectedTabIndex = selectedShop.ordinal,
                containerColor = OrangeContainer,
                contentColor = OrangePrimary,
                modifier = Modifier.clip(MaterialTheme.shapes.medium)
            ) {
                ShopType.values().forEach { shop ->
                    Tab(
                        selected = selectedShop == shop,
                        onClick = { onShopChange(shop) },
                        text = {
                            Text(shop.displayName,
                                fontWeight = if (selectedShop == shop) FontWeight.Bold
                                else FontWeight.Normal)
                        }
                    )
                }
            }

            Spacer(modifier = Modifier.height(16.dp))

            // Current token card
            Card(
                modifier = Modifier.fillMaxWidth(),
                colors = CardDefaults.cardColors(containerColor = OrangePrimary),
                shape = MaterialTheme.shapes.large
            ) {
                Row(
                    modifier = Modifier.padding(20.dp).fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column {
                        Text("Now Serving", style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onPrimary.copy(alpha = 0.8f))
                        Text(
                            if (currentToken == 0) "—"
                            else "${selectedShop.prefix}$currentToken",
                            style = MaterialTheme.typography.headlineMedium,
                            fontWeight = FontWeight.ExtraBold,
                            color = MaterialTheme.colorScheme.onPrimary
                        )
                    }

                    Column(horizontalAlignment = Alignment.End) {
                        Text("Queue Size", style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onPrimary.copy(alpha = 0.8f))
                        Text("${queueList.size} waiting",
                            style = MaterialTheme.typography.titleLarge,
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.onPrimary)
                    }
                }
            }

            Spacer(modifier = Modifier.height(16.dp))

            // Admin action buttons
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                Button(
                    onClick = onNextToken,
                    modifier = Modifier.weight(1f).height(52.dp),
                    enabled = !isLoading && queueList.isNotEmpty(),
                    colors = ButtonDefaults.buttonColors(containerColor = OrangePrimary),
                    shape = MaterialTheme.shapes.medium
                ) {
                    Icon(Icons.Default.SkipNext, null, modifier = Modifier.size(20.dp))
                    Spacer(modifier = Modifier.width(6.dp))
                    Text("Next Token", fontWeight = FontWeight.Bold)
                }

                OutlinedButton(
                    onClick = { showResetDialog = true },
                    modifier = Modifier.weight(1f).height(52.dp),
                    enabled = !isLoading,
                    colors = ButtonDefaults.outlinedButtonColors(contentColor = ErrorRed),
                    border = ButtonDefaults.outlinedButtonBorder.copy(
                        // Can't easily set border color here; handle via outline button defaults
                    ),
                    shape = MaterialTheme.shapes.medium
                ) {
                    Icon(Icons.Default.RestartAlt, null, modifier = Modifier.size(20.dp))
                    Spacer(modifier = Modifier.width(6.dp))
                    Text("Reset Queue", fontWeight = FontWeight.Bold)
                }
            }

            Spacer(modifier = Modifier.height(20.dp))

            // Queue list
            Text("Live Queue (${queueList.size})",
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.SemiBold,
                color = DarkBrown)

            Spacer(modifier = Modifier.height(8.dp))

            if (queueList.isEmpty()) {
                Box(
                    modifier = Modifier.fillMaxWidth().height(200.dp),
                    contentAlignment = Alignment.Center
                ) {
                    Column(horizontalAlignment = Alignment.CenterHorizontally) {
                        Text("🎉", fontSize = 48.sp)
                        Text("Queue is empty!", style = MaterialTheme.typography.bodyLarge,
                            color = LightBrown)
                    }
                }
            } else {
                LazyColumn(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    items(queueList, key = { it.userId }) { token ->
                        AdminQueueItem(
                            token = token,
                            prefix = selectedShop.prefix,
                            isCurrent = token.tokenNumber == currentToken,
                            onMarkDone = { onMarkCompleted(token.userId) }
                        )
                    }
                }
            }
        }
    }

    // Reset confirmation dialog
    if (showResetDialog) {
        AlertDialog(
            onDismissRequest = { showResetDialog = false },
            containerColor = Cream,
            shape = MaterialTheme.shapes.large,
            title = {
                Text("Reset Queue?", fontWeight = FontWeight.Bold, color = DarkBrown)
            },
            text = {
                Text("This will clear all tokens for ${selectedShop.displayName}. This cannot be undone.",
                    color = LightBrown)
            },
            confirmButton = {
                Button(onClick = { showResetDialog = false; onResetQueue() },
                    colors = ButtonDefaults.buttonColors(containerColor = ErrorRed),
                    shape = MaterialTheme.shapes.medium) {
                    Text("Reset", fontWeight = FontWeight.Bold)
                }
            },
            dismissButton = {
                TextButton(onClick = { showResetDialog = false }) {
                    Text("Cancel", color = LightBrown)
                }
            }
        )
    }
}

@Composable
fun AdminQueueItem(
    token: TokenModel,
    prefix: String,
    isCurrent: Boolean,
    onMarkDone: () -> Unit
) {
    val shop = ShopType.valueOf(token.shopType)
    Card(
        modifier = Modifier.fillMaxWidth(),
        colors = CardDefaults.cardColors(
            containerColor = if (isCurrent) OrangeContainer
            else MaterialTheme.colorScheme.surface
        ),
        shape = MaterialTheme.shapes.medium,
        elevation = CardDefaults.cardElevation(if (isCurrent) 4.dp else 1.dp)
    ) {
        Row(
            modifier = Modifier.padding(12.dp).fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically
        ) {
            // Token badge
            Box(
                modifier = Modifier
                    .size(48.dp)
                    .background(
                        if (isCurrent) OrangePrimary else OrangeContainer,
                        MaterialTheme.shapes.medium
                    ),
                contentAlignment = Alignment.Center
            ) {
                Text(
                    "$prefix${token.tokenNumber}",
                    fontWeight = FontWeight.ExtraBold,
                    color = if (isCurrent) MaterialTheme.colorScheme.onPrimary else OrangePrimary
                )
            }

            Spacer(modifier = Modifier.width(12.dp))

            Column(modifier = Modifier.weight(1f)) {
                Text(token.userName, style = MaterialTheme.typography.bodyMedium,
                    fontWeight = FontWeight.SemiBold, color = DarkBrown)
                if (token.extraInfo.isNotBlank()) {
                    Text(token.extraInfo, style = MaterialTheme.typography.bodySmall,
                        color = LightBrown, maxLines = 1)
                }
                if (isCurrent) {
                    Text("● Serving now", style = MaterialTheme.typography.labelSmall,
                        color = OrangePrimary)
                }
            }

            IconButton(onClick = onMarkDone) {
                Icon(Icons.Default.CheckCircle, "Mark done", tint = SuccessGreen)
            }
        }
    }
}

// Extension used above
fun androidx.compose.foundation.layout.RowScope.clip(shape: androidx.compose.ui.graphics.Shape) = this
