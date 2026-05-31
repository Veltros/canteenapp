package com.example.canteen.ui.screen.seller

import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.navigation.NavController
import androidx.navigation.compose.rememberNavController
import com.example.canteen.data.CartItem
import com.example.canteen.data.repository.FirebaseRepository
import com.example.canteen.data.Order
import com.example.canteen.ui.component.SellerBottomNavBar
import com.example.canteen.ui.theme.*
import kotlinx.coroutines.launch
import java.text.NumberFormat
import java.text.SimpleDateFormat
import java.util.*

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun SellerOrderHistoryScreen(navController: NavController) {

    // 🌗 Color scheme variables
    val bgColor = MaterialTheme.colorScheme.background
    val surfaceColor = MaterialTheme.colorScheme.surface
    val onSurfaceColor = MaterialTheme.colorScheme.onSurface
    val onSurfaceVariant = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.6f)
    val outlineVariant = MaterialTheme.colorScheme.outline.copy(alpha = 0.2f)

    val context = LocalContext.current
    val repository = remember { FirebaseRepository(context) }
    val scope = rememberCoroutineScope()

    var orders by remember { mutableStateOf<List<Order>>(emptyList()) }
    var canteenId by remember { mutableStateOf("") }
    var isLoading by remember { mutableStateOf(true) }
    var errorMsg by remember { mutableStateOf<String?>(null) }

    // 🔥 Pecah order, hanya tampilkan item milik kantin seller
    val flatOrders by remember(orders, canteenId) {
        derivedStateOf {
            orders.flatMap { order ->
                order.items
                    .filter { it.canteenId == canteenId }
                    .map { item ->
                        Order(
                            id = order.id + "_" + item.menuId,
                            userId = order.userId,
                            userName = order.userName,
                            items = listOf(item),
                            totalPrice = item.price * item.quantity,
                            status = order.status,
                            canteenId = item.canteenId,
                            canteenName = item.canteenName,
                            createdAt = order.createdAt
                        )
                    }
            }
        }
    }

    val totalRevenue by remember(flatOrders) {
        derivedStateOf { flatOrders.sumOf { it.totalPrice } }
    }
    val totalItems by remember(flatOrders) {
        derivedStateOf { flatOrders.size }
    }

    LaunchedEffect(Unit) {
        scope.launch {
            isLoading = true
            val userResult = repository.getCurrentUser()
            userResult.onSuccess { user ->
                repository.getCanteenByOwnerId(user.id).onSuccess { canteen ->
                    if (canteen != null) {
                        canteenId = canteen.id
                        repository.getCompletedOrdersForSeller(canteen.id).onSuccess { result ->
                            orders = result
                        }.onFailure { errorMsg = it.message }
                    } else {
                        errorMsg = "Kamu belum punya kantin."
                    }
                }
            }.onFailure { errorMsg = "Gagal load data user." }
            isLoading = false
        }
    }

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text("Riwayat Pesanan", fontWeight = FontWeight.Bold, color = onSurfaceColor) },
                navigationIcon = {
                    IconButton(onClick = { navController.popBackStack() }) {
                        Icon(Icons.Default.ArrowBack, null, tint = onSurfaceColor)
                    }
                },
                colors = TopAppBarDefaults.topAppBarColors(containerColor = surfaceColor)
            )
        },
        bottomBar = {
            SellerBottomNavBar(navController = navController, currentRoute = "seller_order_history")
        },
        containerColor = bgColor
    ) { padding ->

        when {
            isLoading -> {
                Box(Modifier.fillMaxSize().padding(padding), Alignment.Center) {
                    CircularProgressIndicator(color = YellowPrimary)
                }
            }

            errorMsg != null -> {
                Box(Modifier.fillMaxSize().padding(padding), Alignment.Center) {
                    Column(horizontalAlignment = Alignment.CenterHorizontally) {
                        Icon(Icons.Default.ErrorOutline, null, modifier = Modifier.size(64.dp), tint = RedError)
                        Spacer(Modifier.height(12.dp))
                        Text(errorMsg ?: "Terjadi kesalahan", color = onSurfaceVariant)
                    }
                }
            }

            flatOrders.isEmpty() -> {
                Box(Modifier.fillMaxSize().padding(padding), Alignment.Center) {
                    Column(horizontalAlignment = Alignment.CenterHorizontally) {
                        Icon(Icons.Default.History, null, modifier = Modifier.size(64.dp), tint = outlineVariant)
                        Spacer(Modifier.height(12.dp))
                        Text("Belum ada pesanan selesai", color = onSurfaceVariant, fontSize = 16.sp)
                    }
                }
            }

            else -> {
                LazyColumn(
                    modifier = Modifier.fillMaxSize().padding(padding),
                    contentPadding = PaddingValues(16.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    item {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(12.dp)
                        ) {
                            StatCard(
                                modifier = Modifier.weight(1f),
                                icon = Icons.Default.Receipt,
                                label = "Total Item",
                                value = "$totalItems item"
                            )
                            StatCard(
                                modifier = Modifier.weight(1f),
                                icon = Icons.Default.AttachMoney,
                                label = "Total Pendapatan",
                                value = "Rp ${NumberFormat.getNumberInstance(Locale("id")).format(totalRevenue)}"
                            )
                        }
                        Spacer(Modifier.height(4.dp))
                    }

                    items(flatOrders, key = { it.id }) { order ->
                        OrderHistoryCard(order = order)
                    }
                }
            }
        }
    }
}

@Composable
fun StatCard(
    modifier: Modifier = Modifier,
    icon: ImageVector,
    label: String,
    value: String
) {
    val surfaceColor = MaterialTheme.colorScheme.surface
    val onSurfaceColor = MaterialTheme.colorScheme.onSurface
    val onSurfaceVariant = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.6f)

    Card(
        modifier = modifier,
        shape = RoundedCornerShape(16.dp),
        colors = CardDefaults.cardColors(containerColor = surfaceColor),
        elevation = CardDefaults.cardElevation(2.dp)
    ) {
        Column(
            modifier = Modifier.padding(16.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Icon(icon, null, tint = YellowPrimary, modifier = Modifier.size(28.dp))
            Spacer(Modifier.height(8.dp))
            Text(value, fontWeight = FontWeight.Bold, fontSize = 14.sp, color = onSurfaceColor)
            Text(label, fontSize = 11.sp, color = onSurfaceVariant)
        }
    }
}

@Composable
fun OrderHistoryCard(order: Order) {
    val surfaceColor = MaterialTheme.colorScheme.surface
    val onSurfaceColor = MaterialTheme.colorScheme.onSurface
    val onSurfaceVariant = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.6f)
    val outlineVariant = MaterialTheme.colorScheme.outline.copy(alpha = 0.2f)

    val dateFormat = remember { SimpleDateFormat("dd MMM yyyy, HH:mm", Locale("id")) }
    val formattedDate = dateFormat.format(Date(order.createdAt))
    val item = order.items.firstOrNull()

    Card(
        shape = RoundedCornerShape(16.dp),
        colors = CardDefaults.cardColors(containerColor = surfaceColor),
        elevation = CardDefaults.cardElevation(2.dp),
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(modifier = Modifier.padding(16.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(Icons.Default.Person, null, modifier = Modifier.size(16.dp), tint = onSurfaceVariant)
                    Spacer(Modifier.width(4.dp))
                    Text(order.userName, fontWeight = FontWeight.Bold, fontSize = 14.sp, color = onSurfaceColor)
                }
                Card(
                    shape = RoundedCornerShape(8.dp),
                    colors = CardDefaults.cardColors(containerColor = Color(0xFF4CAF50).copy(alpha = 0.1f))
                ) {
                    Text(
                        "✅ Selesai",
                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp),
                        fontSize = 10.sp, fontWeight = FontWeight.Bold, color = Color(0xFF4CAF50)
                    )
                }
            }

            Spacer(Modifier.height(4.dp))
            Text(formattedDate, fontSize = 11.sp, color = onSurfaceVariant)

            Spacer(Modifier.height(12.dp))
            HorizontalDivider(color = outlineVariant)
            Spacer(Modifier.height(12.dp))

            if (item != null) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Text(
                        "${item.quantity}x ${item.name}",
                        fontSize = 13.sp, color = onSurfaceColor, modifier = Modifier.weight(1f)
                    )
                    Text(
                        "Rp ${NumberFormat.getNumberInstance(Locale("id")).format(item.price * item.quantity)}",
                        fontSize = 13.sp, color = onSurfaceVariant, fontWeight = FontWeight.Medium
                    )
                }
            }

            Spacer(Modifier.height(12.dp))
            HorizontalDivider(color = outlineVariant)
            Spacer(Modifier.height(8.dp))

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text("Total", fontWeight = FontWeight.Bold, fontSize = 14.sp, color = onSurfaceColor)
                Text(
                    "Rp ${NumberFormat.getNumberInstance(Locale("id")).format(order.totalPrice)}",
                    fontWeight = FontWeight.Bold, fontSize = 16.sp, color = YellowPrimary
                )
            }
        }
    }
}

@Preview(showBackground = true, showSystemUi = true, name = "Seller Order History Screen")
@Composable
fun SellerOrderHistoryScreenPreview() {
    SellerOrderHistoryScreen(navController = rememberNavController())
}