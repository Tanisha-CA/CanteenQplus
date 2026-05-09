package com.canteenqplus.activities

import android.content.Intent
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.viewModels
import androidx.compose.animation.*
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.canteenqplus.models.ShopType
import com.canteenqplus.ui.theme.*
import com.canteenqplus.viewmodels.AuthViewModel

class HomeActivity : ComponentActivity() {
    private val authViewModel: AuthViewModel by viewModels()

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContent {
            // Read dark mode preference
            var darkMode by remember { mutableStateOf(false) }
            val user by authViewModel.currentUser.collectAsState()

            CanteenQPlusTheme(darkTheme = darkMode) {
                HomeScreen(
                    userName = user?.name ?: "Guest",
                    darkMode = darkMode,
                    onToggleDarkMode = { darkMode = !darkMode },
                    onShopSelected = { shopType ->
                        val intent = Intent(this, QueueActivity::class.java)
                        intent.putExtra("shopType", shopType.name)
                        startActivity(intent)
                    },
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
fun HomeScreen(
    userName: String,
    darkMode: Boolean,
    onToggleDarkMode: () -> Unit,
    onShopSelected: (ShopType) -> Unit,
    onLogout: () -> Unit
) {
    Scaffold(
        topBar = {
            TopAppBar(
                title = {
                    Column {
                        Text("CanteenQ+", fontWeight = FontWeight.ExtraBold,
                            style = MaterialTheme.typography.titleLarge,
                            color = DarkBrown)
                        Text("Hello, $userName 👋", style = MaterialTheme.typography.bodySmall,
                            color = LightBrown)
                    }
                },
                actions = {
                    // Dark mode toggle
                    IconButton(onClick = onToggleDarkMode) {
                        Icon(
                            if (darkMode) Icons.Default.LightMode else Icons.Default.DarkMode,
                            contentDescription = "Toggle theme",
                            tint = OrangePrimary
                        )
                    }
                    // Logout
                    IconButton(onClick = onLogout) {
                        Icon(Icons.Default.Logout, contentDescription = "Logout", tint = LightBrown)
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
                .padding(24.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Spacer(modifier = Modifier.height(16.dp))

            // Header card
            Card(
                modifier = Modifier.fillMaxWidth(),
                colors = CardDefaults.cardColors(containerColor = OrangeContainer),
                shape = MaterialTheme.shapes.large
            ) {
                Column(
                    modifier = Modifier.padding(20.dp),
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    Text("🎫", fontSize = 40.sp)
                    Spacer(modifier = Modifier.height(8.dp))
                    Text("Get Your Digital Token",
                        style = MaterialTheme.typography.titleLarge,
                        fontWeight = FontWeight.Bold,
                        color = DarkBrown)
                    Text("No more standing in lines. Track your queue in real-time.",
                        style = MaterialTheme.typography.bodyMedium,
                        color = LightBrown,
                        modifier = Modifier.padding(top = 4.dp))
                }
            }

            Spacer(modifier = Modifier.height(32.dp))

            Text("Select a Service", style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.SemiBold, color = DarkBrown,
                modifier = Modifier.fillMaxWidth())

            Spacer(modifier = Modifier.height(16.dp))

            // Canteen card
            ShopCard(
                icon = "🍔",
                title = "Canteen",
                description = "Order food & get your token",
                accentColor = OrangePrimary,
                onClick = { onShopSelected(ShopType.CANTEEN) }
            )

            Spacer(modifier = Modifier.height(16.dp))

            // Print shop card
            ShopCard(
                icon = "🖨️",
                title = "Print Shop",
                description = "Print documents & assignments",
                accentColor = LightBrown,
                onClick = { onShopSelected(ShopType.PRINTSHOP) }
            )

            Spacer(modifier = Modifier.weight(1f))

            // How it works
            Card(
                modifier = Modifier.fillMaxWidth(),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant),
                shape = MaterialTheme.shapes.medium
            ) {
                Column(modifier = Modifier.padding(16.dp)) {
                    Text("How it works", style = MaterialTheme.typography.labelLarge,
                        color = DarkBrown, fontWeight = FontWeight.SemiBold)
                    Spacer(modifier = Modifier.height(8.dp))
                    HowItWorksStep("1️⃣", "Pick a service above")
                    HowItWorksStep("2️⃣", "Generate your digital token")
                    HowItWorksStep("3️⃣", "Track queue live & get notified")
                }
            }
        }
    }
}

@Composable
fun ShopCard(
    icon: String,
    title: String,
    description: String,
    accentColor: Color,
    onClick: () -> Unit
) {
    Card(
        modifier = Modifier
            .fillMaxWidth()
            .clickable { onClick() },
        shape = MaterialTheme.shapes.large,
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        elevation = CardDefaults.cardElevation(defaultElevation = 4.dp)
    ) {
        Row(
            modifier = Modifier.padding(20.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            // Icon background
            Box(
                modifier = Modifier
                    .size(60.dp)
                    .background(accentColor.copy(alpha = 0.12f), MaterialTheme.shapes.medium),
                contentAlignment = Alignment.Center
            ) {
                Text(icon, fontSize = 28.sp)
            }

            Spacer(modifier = Modifier.width(16.dp))

            Column(modifier = Modifier.weight(1f)) {
                Text(title, style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold, color = DarkBrown)
                Text(description, style = MaterialTheme.typography.bodySmall,
                    color = LightBrown)
            }

            Icon(Icons.Default.ChevronRight, null, tint = accentColor)
        }
    }
}

@Composable
fun HowItWorksStep(number: String, text: String) {
    Row(
        modifier = Modifier.padding(vertical = 4.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text(number, fontSize = 16.sp)
        Spacer(modifier = Modifier.width(8.dp))
        Text(text, style = MaterialTheme.typography.bodySmall, color = LightBrown)
    }
}
