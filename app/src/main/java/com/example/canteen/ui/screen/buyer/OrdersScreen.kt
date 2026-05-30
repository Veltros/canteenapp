package com.example.canteen.ui.screen.buyer

import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.ReceiptLong
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.navigation.NavController
import com.example.canteen.data.repository.FirebaseRepository
import com.example.canteen.data.Order
import com.example.canteen.ui.component.BottomNavBar
import com.example.canteen.ui.theme.*
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import java.text.NumberFormat
import java.text.SimpleDateFormat
import java.util.*
import androidx.compose.ui.platform.LocalContext

@Composable
fun OrdersScreen(navController: NavController) {
    val context = LocalContext.current
    val repository = remember { FirebaseRepository(context) }
    val scope = rememberCoroutineScope()

    var orders by remember { mutableStateOf<List<Order>>(emptyList()) }
    var isLoading by remember { mutableStateOf(true) }
    var cartCount by remember { mutableStateOf(0) }

    fun loadData() {
        scope.launch {
            val userResult = repository.getCurrentUser()
            userResult.onSuccess { user ->
                repository.getOrdersByUser(user.id).onSuccess { orders = it }
                repository.getCartCount(user.id).onSuccess { cartCount = it }
            }
            isLoading = false
        }
    }

    LaunchedEffect(Unit) {
        loadData()
        while (true) {
            delay(10000)
            loadData()
        }
    }

    // ── Group orders by day ────────────────────────────────
    val groupedOrders: Map<String, List<Order>> = remember(orders) {
        val today = Calendar.getInstance()
        val yesterday = Calendar.getInstance().apply { add(Calendar.DAY_OF_YEAR, -1) }
        val sdf = SimpleDateFormat("dd MMM yyyy", Locale("id", "ID"))

        orders
            .sortedByDescending { it.createdAt }
            .groupBy { order ->
                val orderCal = Calendar.getInstance().apply { timeInMillis = order.createdAt }
                when {
                    isSameDay(orderCal, today)     -> "Hari ini"
                    isSameDay(orderCal, yesterday) -> "Kemarin"
                    else -> sdf.format(Date(order.createdAt))
                }
            }
    }

    Scaffold(
        bottomBar = {
            BottomNavBar(
                navController = navController,
                currentRoute = "orders",
                cartCount = cartCount
            )
        },
        containerColor = GrayBg
    ) { paddingValues ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(paddingValues)
        ) {
            // ── Top Bar ───────────────────────────────────────────
            Surface(
                modifier = Modifier.fillMaxWidth(),
                color = White,
                shadowElevation = 1.dp
            ) {
                Text(
                    text = "Pesanan Saya",
                    fontSize = 18.sp,
                    fontWeight = FontWeight.Bold,
                    modifier = Modifier.padding(16.dp)
                )
            }

            if (isLoading) {
                Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                    CircularProgressIndicator(color = YellowPrimary)
                }
            } else if (orders.isEmpty()) {
                Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                    Column(horizontalAlignment = Alignment.CenterHorizontally) {
                        Icon(
                            Icons.Default.ReceiptLong,
                            null,
                            modifier = Modifier.size(64.dp),
                            tint = GrayInput
                        )
                        Spacer(modifier = Modifier.height(12.dp))
                        Text("Belum ada pesanan", color = GrayText)
                    }
                }
            } else {
                LazyColumn(
                    modifier = Modifier.fillMaxSize(),
                    contentPadding = PaddingValues(16.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    groupedOrders.forEach { (dayLabel, dayOrders) ->

                        // ── Label hari ─────────────────────────
                        item {
                            Text(
                                text = dayLabel,
                                fontSize = 13.sp,
                                fontWeight = FontWeight.Bold,
                                color = GrayText,
                                modifier = Modifier.padding(vertical = 4.dp)
                            )
                        }

                        // ── Order cards per hari ───────────────
                        items(dayOrders, key = { it.id }) { order ->
                            BuyerOrderCard(order = order)
                            Spacer(modifier = Modifier.height(8.dp))
                        }
                    }
                }
            }
        }
    }
}

// ── Helper: cek apakah 2 Calendar di hari yang sama ───────────
fun isSameDay(a: Calendar, b: Calendar): Boolean =
    a.get(Calendar.YEAR) == b.get(Calendar.YEAR) &&
            a.get(Calendar.DAY_OF_YEAR) == b.get(Calendar.DAY_OF_YEAR)


@Composable
fun BuyerOrderCard(order: Order) {
    val dateFormat = remember { SimpleDateFormat("HH:mm", Locale("id")) }

    val (statusLabel, statusColor, bgColor) = when (order.status) {
        "pending" -> Triple("Menunggu Konfirmasi", Color(0xFFFFA000), Color(0xFFFFF8E1))
        "processing", "diproses" -> Triple("Sedang Diproses", Color(0xFF2196F3), Color(0xFFE3F2FD))
        "done", "completed", "selesai" -> Triple("Selesai", GreenSuccess, Color(0xFFE8F5E9))
        else -> Triple(order.status, GrayText, GrayInput)
    }

    Card(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(16.dp),
        colors = CardDefaults.cardColors(containerColor = White),
        elevation = CardDefaults.cardElevation(2.dp)
    ) {
        Column(modifier = Modifier.padding(16.dp)) {
            // Header
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.Top
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(order.canteenName, fontWeight = FontWeight.Bold, fontSize = 15.sp)
                    // Sekarang cukup tampilkan jam saja karena sudah dikelompokkan per hari
                    Text(
                        dateFormat.format(Date(order.createdAt)),
                        fontSize = 11.sp,
                        color = GrayText
                    )
                }

                Card(
                    shape = RoundedCornerShape(8.dp),
                    colors = CardDefaults.cardColors(containerColor = bgColor)
                ) {
                    Text(
                        text = statusLabel,
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp),
                        fontSize = 10.sp,
                        fontWeight = FontWeight.Bold,
                        color = statusColor
                    )
                }
            }

            Spacer(modifier = Modifier.height(12.dp))
            HorizontalDivider(color = GrayBg, thickness = 1.dp)
            Spacer(modifier = Modifier.height(12.dp))

            // Items
            order.items.forEach { item ->
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(vertical = 2.dp),
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Text("${item.quantity}x ${item.name}", fontSize = 13.sp, color = Black)
                    Text(
                        "Rp ${NumberFormat.getNumberInstance(Locale("id")).format(item.price * item.quantity)}",
                        fontSize = 13.sp,
                        color = GrayText
                    )
                }
            }

            Spacer(modifier = Modifier.height(12.dp))
            HorizontalDivider(color = GrayBg, thickness = 1.dp)
            Spacer(modifier = Modifier.height(12.dp))

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text("Total Pembayaran", fontSize = 12.sp, color = GrayText)
                Text(
                    "Rp ${NumberFormat.getNumberInstance(Locale("id")).format(order.totalPrice)}",
                    fontWeight = FontWeight.ExtraBold,
                    fontSize = 16.sp,
                    color = Black
                )
            }
        }
    }
}