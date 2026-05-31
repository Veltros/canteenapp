package com.example.canteen.ui.screen.buyer

import android.content.Context
import androidx.compose.animation.core.*
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.Logout
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.navigation.NavController
import coil.compose.AsyncImage
import com.example.canteen.data.Order
import com.example.canteen.data.repository.FirebaseRepository
import com.example.canteen.ui.component.BottomNavBar
import com.example.canteen.ui.theme.*
import kotlinx.coroutines.launch
import java.text.NumberFormat
import java.text.SimpleDateFormat
import java.util.*

data class MonthlySpending(
    val month: String,
    val total: Int
)

@Composable
fun ProfileScreen(navController: NavController) {

    // 🌗 Color scheme variables
    val bgColor = MaterialTheme.colorScheme.background
    val surfaceColor = MaterialTheme.colorScheme.surface
    val onSurfaceColor = MaterialTheme.colorScheme.onSurface
    val onSurfaceVariant = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.6f)
    val outlineVariant = MaterialTheme.colorScheme.outline.copy(alpha = 0.4f)

    val context = LocalContext.current
    val repository = remember { FirebaseRepository(context) }
    val scope = rememberCoroutineScope()

    val sharedPref = context.getSharedPreferences("user_session", Context.MODE_PRIVATE)
    val userEmail = sharedPref.getString("email", "") ?: ""
    val userName  = sharedPref.getString("name", "User") ?: "User"
    val userRole  = sharedPref.getString("role", "buyer") ?: "buyer"
    val profileImage = sharedPref.getString("profile_image", null)

    var cartCount   by remember { mutableStateOf(0) }
    var orders      by remember { mutableStateOf<List<Order>>(emptyList()) }
    var monthlyData by remember { mutableStateOf<List<MonthlySpending>>(emptyList()) }
    var isLoading   by remember { mutableStateOf(true) }
    var showLogoutDialog by remember { mutableStateOf(false) }

    val recentOrders = remember(orders) { orders.take(3) }

    LaunchedEffect(Unit) {
        scope.launch {
            val userId = repository.getCurrentUserId()
            if (userId != null) {
                repository.getCartCount(userId).onSuccess { cartCount = it }
                repository.getOrdersByUser(userId).onSuccess { fetchedOrders ->
                    orders = fetchedOrders

                    val cal = Calendar.getInstance()
                    val monthLabels = (5 downTo 0).map { offset ->
                        (cal.clone() as Calendar).apply {
                            add(Calendar.MONTH, -offset)
                        }.let { c ->
                            Triple(
                                SimpleDateFormat("MMM", Locale("id", "ID")).format(c.time),
                                c.get(Calendar.YEAR),
                                c.get(Calendar.MONTH)
                            )
                        }
                    }

                    monthlyData = monthLabels.map { (label, year, month) ->
                        val total = fetchedOrders
                            .filter { order ->
                                val c = Calendar.getInstance()
                                    .apply { timeInMillis = order.createdAt }
                                c.get(Calendar.YEAR) == year &&
                                        c.get(Calendar.MONTH) == month
                            }
                            .sumOf { it.totalPrice }
                        MonthlySpending(label, total)
                    }
                }
            }
            isLoading = false
        }
    }

    if (showLogoutDialog) {
        AlertDialog(
            onDismissRequest = { showLogoutDialog = false },
            icon = { Icon(Icons.Default.Logout, null, tint = RedError) },
            title = { Text("Logout", color = onSurfaceColor) },
            text = { Text("Yakin ingin keluar dari akun kamu?", color = onSurfaceVariant) },
            containerColor = surfaceColor,
            confirmButton = {
                Button(
                    onClick = {
                        showLogoutDialog = false
                        sharedPref.edit().clear().apply()
                        repository.logout()
                        navController.navigate("login") {
                            popUpTo(0) { inclusive = true }
                        }
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = RedError)
                ) { Text("Logout") }
            },
            dismissButton = {
                TextButton(onClick = { showLogoutDialog = false }) {
                    Text("Batal")
                }
            }
        )
    }

    Scaffold(
        bottomBar = {
            BottomNavBar(
                navController = navController,
                currentRoute = "profile",
                cartCount = cartCount
            )
        }
    ) { paddingValues ->

        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .background(bgColor)
                .padding(paddingValues)
        ) {

            // ── 1. Profile Header ──────────────────────────────
            item {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .background(YellowPrimary)  // Tetap kuning untuk branding
                        .padding(32.dp),
                    contentAlignment = Alignment.Center
                ) {
                    Column(horizontalAlignment = Alignment.CenterHorizontally) {

                        // Avatar
                        Box(
                            modifier = Modifier
                                .size(80.dp)
                                .clip(CircleShape)
                                .background(surfaceColor),
                            contentAlignment = Alignment.Center
                        ) {
                            if (!profileImage.isNullOrEmpty()) {
                                AsyncImage(
                                    model = profileImage,
                                    contentDescription = "Foto Profil",
                                    modifier = Modifier
                                        .size(80.dp)
                                        .clip(CircleShape),
                                    contentScale = ContentScale.Crop
                                )
                            } else {
                                Text(
                                    text = userName.firstOrNull()?.toString()?.uppercase() ?: "?",
                                    fontSize = 32.sp,
                                    fontWeight = FontWeight.Bold,
                                    color = YellowPrimary
                                )
                            }
                        }

                        Spacer(modifier = Modifier.height(16.dp))
                        Text(userName, fontSize = 24.sp, fontWeight = FontWeight.Bold, color = Color.White)
                        Spacer(modifier = Modifier.height(4.dp))
                        Text(userEmail, fontSize = 14.sp, color = Color.White.copy(alpha = 0.8f))
                        Spacer(modifier = Modifier.height(16.dp))

                        Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                            OutlinedButton(
                                onClick = { navController.navigate("edit_profile") },
                                colors = ButtonDefaults.outlinedButtonColors(contentColor = Color.White),
                                border = ButtonDefaults.outlinedButtonBorder.copy(
                                    brush = SolidColor(Color.White)
                                )
                            ) {
                                Icon(Icons.Default.Edit, null, modifier = Modifier.size(16.dp))
                                Spacer(modifier = Modifier.width(6.dp))
                                Text("Edit Profil")
                            }

                            OutlinedButton(
                                onClick = { showLogoutDialog = true },
                                colors = ButtonDefaults.outlinedButtonColors(contentColor = Color.White),
                                border = ButtonDefaults.outlinedButtonBorder.copy(
                                    brush = SolidColor(Color.White)
                                )
                            ) {
                                Text("Logout")
                            }
                        }
                    }
                }
            }

            // ── 2. Seller Request ──────────────────────────────
            if (userRole == "buyer") {
                item {
                    Card(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 16.dp, vertical = 8.dp),
                        shape = RoundedCornerShape(16.dp),
                        colors = CardDefaults.cardColors(containerColor = surfaceColor),
                        elevation = CardDefaults.cardElevation(2.dp)
                    ) {
                        Column(modifier = Modifier.padding(16.dp)) {
                            Text(
                                "Ingin jadi seller? 🏪",
                                fontSize = 16.sp,
                                fontWeight = FontWeight.Bold,
                                color = onSurfaceColor
                            )
                            Spacer(modifier = Modifier.height(8.dp))
                            Text(
                                "Buka kantin kamu sendiri dan jual makanan di aplikasi ini",
                                fontSize = 14.sp,
                                color = onSurfaceVariant
                            )
                            Spacer(modifier = Modifier.height(12.dp))
                            Button(
                                onClick = { navController.navigate("seller_request") },
                                colors = ButtonDefaults.buttonColors(
                                    containerColor = YellowPrimary,
                                    contentColor = Color.Black
                                ),
                                modifier = Modifier.fillMaxWidth(),
                                shape = RoundedCornerShape(12.dp)
                            ) {
                                Text("Ajukan Jadi Seller", fontWeight = FontWeight.Bold)
                            }
                        }
                    }
                }
            }

            // ── 3. Activity Chart ──────────────────────────────
            item {
                Card(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp, vertical = 8.dp),
                    shape = RoundedCornerShape(16.dp),
                    colors = CardDefaults.cardColors(containerColor = surfaceColor),
                    elevation = CardDefaults.cardElevation(2.dp)
                ) {
                    Column(modifier = Modifier.padding(16.dp)) {
                        Text("Activity", fontSize = 18.sp, fontWeight = FontWeight.Bold, color = onSurfaceColor)
                        Spacer(modifier = Modifier.height(4.dp))
                        Text("Data belanja 6 bulan terakhir", fontSize = 12.sp, color = onSurfaceVariant)
                        Spacer(modifier = Modifier.height(16.dp))

                        if (isLoading) {
                            Box(
                                modifier = Modifier.fillMaxWidth().height(120.dp),
                                contentAlignment = Alignment.Center
                            ) {
                                CircularProgressIndicator(color = YellowPrimary)
                            }
                        } else {
                            SpendingBarChart(
                                data = monthlyData,
                                modifier = Modifier.fillMaxWidth().height(120.dp)
                            )
                        }
                    }
                }
            }

            // ── 4. Order History Header ────────────────────────
            item {
                Spacer(modifier = Modifier.height(8.dp))
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Text(
                        "Order History",
                        fontSize = 18.sp,
                        fontWeight = FontWeight.Bold,
                        color = onSurfaceColor
                    )
                    TextButton(onClick = { navController.navigate("orders") }) {
                        Text("Lihat Semua", fontSize = 12.sp, color = YellowPrimary)
                    }
                }
                Spacer(modifier = Modifier.height(8.dp))
            }

            // ── 4a. Loading / Empty / List ─────────────────────
            if (isLoading) {
                item {
                    Box(
                        modifier = Modifier.fillMaxWidth().height(100.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        CircularProgressIndicator(color = YellowPrimary)
                    }
                }
            } else if (orders.isEmpty()) {
                item {
                    Card(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 16.dp),
                        shape = RoundedCornerShape(16.dp),
                        colors = CardDefaults.cardColors(containerColor = surfaceColor),
                        elevation = CardDefaults.cardElevation(2.dp)
                    ) {
                        Box(
                            modifier = Modifier.fillMaxWidth().padding(32.dp),
                            contentAlignment = Alignment.Center
                        ) {
                            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                                Text("🛍️", fontSize = 32.sp)
                                Spacer(modifier = Modifier.height(8.dp))
                                Text("Belum ada pesanan", fontSize = 14.sp, color = onSurfaceVariant)
                            }
                        }
                    }
                }
            } else {
                item {
                    LazyRow(
                        contentPadding = PaddingValues(horizontal = 16.dp),
                        horizontalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        items(recentOrders) { order ->
                            OrderHistoryCard(
                                order = order,
                                modifier = Modifier.width(160.dp)
                            )
                        }
                    }
                }
            }

            item { Spacer(modifier = Modifier.height(16.dp)) }
        }
    }
}

// ─────────────────────────────────────────────
// Bar Chart
// ─────────────────────────────────────────────
@Composable
fun SpendingBarChart(
    data: List<MonthlySpending>,
    modifier: Modifier = Modifier
) {
    val onSurfaceVariant = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.6f)
    val maxVal = data.maxOfOrNull { it.total }.takeIf { it != null && it > 0 } ?: 1

    val animProgress = remember { Animatable(0f) }
    LaunchedEffect(data) {
        animProgress.animateTo(
            targetValue = 1f,
            animationSpec = tween(durationMillis = 800, easing = EaseOutCubic)
        )
    }

    Column(modifier = modifier) {
        Row(
            modifier = Modifier.weight(1f).fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceEvenly,
            verticalAlignment = Alignment.Bottom
        ) {
            data.forEach { item ->
                val fraction = item.total.toFloat() / maxVal
                val animated = (fraction * animProgress.value).coerceIn(0.04f, 1f)

                Column(
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.Bottom,
                    modifier = Modifier.weight(1f)
                ) {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth(0.55f)
                            .fillMaxHeight(animated)
                            .clip(RoundedCornerShape(topStart = 6.dp, topEnd = 6.dp))
                            .background(
                                if (item.total > 0) YellowPrimary
                                else onSurfaceVariant.copy(alpha = 0.2f)
                            )
                    )
                }
            }
        }

        Spacer(modifier = Modifier.height(6.dp))

        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceEvenly) {
            data.forEach { item ->
                Text(
                    text = item.month,
                    fontSize = 11.sp,
                    color = onSurfaceVariant,
                    modifier = Modifier.weight(1f),
                    textAlign = TextAlign.Center
                )
            }
        }
    }
}

// ─────────────────────────────────────────────
// Order History Card — tile style
// ─────────────────────────────────────────────
@Composable
fun OrderHistoryCard(
    order: Order,
    modifier: Modifier = Modifier
) {
    val surfaceColor = MaterialTheme.colorScheme.surface
    val onSurfaceColor = MaterialTheme.colorScheme.onSurface
    val onSurfaceVariant = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.6f)

    val formatter = NumberFormat.getCurrencyInstance(Locale("id", "ID")).apply {
        maximumFractionDigits = 0
    }

    val statusColor = when (order.status.lowercase()) {
        "completed", "done", "selesai" -> Color(0xFF4CAF50)
        "pending"                       -> Color(0xFFFFA000)
        "processing"                    -> Color(0xFF2196F3)
        "cancelled", "dibatalkan"       -> Color(0xFFF44336)
        else                            -> onSurfaceVariant
    }
    val statusLabel = when (order.status.lowercase()) {
        "pending"                 -> "Menunggu"
        "processing"              -> "Diproses"
        "completed", "done"       -> "Selesai"
        "cancelled", "dibatalkan" -> "Dibatalkan"
        else -> order.status.replaceFirstChar { it.uppercase() }
    }

    val firstItem = order.items.firstOrNull()

    Card(
        modifier = modifier,
        shape = RoundedCornerShape(16.dp),
        colors = CardDefaults.cardColors(containerColor = surfaceColor),
        elevation = CardDefaults.cardElevation(2.dp)
    ) {
        Column {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(120.dp)
                    .clip(RoundedCornerShape(topStart = 16.dp, topEnd = 16.dp))
                    .background(onSurfaceVariant.copy(alpha = 0.1f))
            ) {
                AsyncImage(
                    model = firstItem?.imageUrl,
                    contentDescription = firstItem?.name,
                    contentScale = ContentScale.Crop,
                    modifier = Modifier.fillMaxSize()
                )
                Surface(
                    modifier = Modifier
                        .align(Alignment.TopEnd)
                        .padding(6.dp),
                    shape = RoundedCornerShape(20.dp),
                    color = statusColor.copy(alpha = 0.9f)
                ) {
                    Text(
                        text = statusLabel,
                        fontSize = 9.sp,
                        fontWeight = FontWeight.SemiBold,
                        color = Color.White,
                        modifier = Modifier.padding(horizontal = 7.dp, vertical = 3.dp)
                    )
                }
                if (order.items.size > 1) {
                    Surface(
                        modifier = Modifier
                            .align(Alignment.TopStart)
                            .padding(6.dp),
                        shape = RoundedCornerShape(20.dp),
                        color = Color.Black.copy(alpha = 0.55f)
                    ) {
                        Text(
                            text = "+${order.items.size - 1} lainnya",
                            fontSize = 9.sp,
                            color = Color.White,
                            modifier = Modifier.padding(horizontal = 7.dp, vertical = 3.dp)
                        )
                    }
                }
            }

            Column(modifier = Modifier.padding(10.dp)) {
                Text(
                    text = firstItem?.name ?: "-",
                    fontSize = 13.sp,
                    fontWeight = FontWeight.Bold,
                    color = onSurfaceColor,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Spacer(modifier = Modifier.height(2.dp))
                Text(
                    text = order.canteenName,
                    fontSize = 11.sp,
                    color = onSurfaceVariant,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Spacer(modifier = Modifier.height(6.dp))
                Text(
                    text = formatter.format(order.totalPrice),
                    fontSize = 13.sp,
                    fontWeight = FontWeight.Bold,
                    color = onSurfaceColor
                )
            }
        }
    }
}