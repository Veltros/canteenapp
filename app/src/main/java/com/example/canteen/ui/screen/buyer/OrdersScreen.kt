package com.example.canteen.ui.screen.buyer

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.ReceiptLong
import androidx.compose.material.icons.filled.Store
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.navigation.NavController
import com.example.canteen.data.CartItem
import com.example.canteen.data.Order
import com.example.canteen.data.repository.FirebaseRepository
import com.example.canteen.ui.component.BottomNavBar
import com.example.canteen.ui.theme.*
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import java.text.NumberFormat
import java.text.SimpleDateFormat
import java.util.*

@Composable
fun OrdersScreen(navController: NavController) {

    val bgColor = MaterialTheme.colorScheme.background
    val surfaceColor = MaterialTheme.colorScheme.surface
    val onSurfaceColor = MaterialTheme.colorScheme.onSurface
    val onSurfaceVariant = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.6f)
    val outlineVariant = MaterialTheme.colorScheme.outline.copy(alpha = 0.4f)

    val context = LocalContext.current
    val repository = remember { FirebaseRepository(context) }
    val scope = rememberCoroutineScope()

    var orders by remember { mutableStateOf<List<Order>>(emptyList()) }
    var isLoading by remember { mutableStateOf(true) }
    var cartCount by remember { mutableStateOf(0) }

    // Bulan yang dipilih, default bulan sekarang (0 = Jan, 11 = Des)
    val currentMonth = remember { Calendar.getInstance().get(Calendar.MONTH) }
    val currentYear = remember { Calendar.getInstance().get(Calendar.YEAR) }
    var selectedMonth by remember { mutableStateOf(currentMonth) }

    val monthRowState = rememberLazyListState()

    val monthNames = listOf(
        "Jan", "Feb", "Mar", "Apr", "Mei", "Jun",
        "Jul", "Agu", "Sep", "Okt", "Nov", "Des"
    )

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
        // Scroll ke bulan sekarang
        monthRowState.animateScrollToItem(currentMonth)
        while (true) {
            delay(10000)
            loadData()
        }
    }

    // Filter order berdasarkan bulan + tahun yang dipilih
    val filteredOrders by remember(orders, selectedMonth) {
        derivedStateOf {
            orders.filter { order ->
                val cal = Calendar.getInstance().apply { timeInMillis = order.createdAt }
                cal.get(Calendar.MONTH) == selectedMonth &&
                        cal.get(Calendar.YEAR) == currentYear
            }
        }
    }

    // Grouping per hari
    val groupedOrders: Map<String, List<Order>> = remember(filteredOrders) {
        val today = Calendar.getInstance()
        val yesterday = Calendar.getInstance().apply { add(Calendar.DAY_OF_YEAR, -1) }
        val sdf = SimpleDateFormat("dd MMM yyyy", Locale("id", "ID"))

        filteredOrders
            .sortedByDescending { it.createdAt }
            .groupBy { order ->
                val orderCal = Calendar.getInstance().apply { timeInMillis = order.createdAt }
                when {
                    isSameDay(orderCal, today) -> "Hari ini"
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
        containerColor = bgColor
    ) { paddingValues ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(paddingValues)
        ) {
            // Header
            Surface(
                modifier = Modifier.fillMaxWidth(),
                color = surfaceColor,
                shadowElevation = 1.dp
            ) {
                Column {
                    Text(
                        text = "Pesanan Saya",
                        fontSize = 18.sp,
                        fontWeight = FontWeight.Bold,
                        color = onSurfaceColor,
                        modifier = Modifier.padding(start = 16.dp, end = 16.dp, top = 16.dp, bottom = 12.dp)
                    )

                    // Month filter row
                    LazyRow(
                        state = monthRowState,
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(bottom = 12.dp),
                        contentPadding = PaddingValues(horizontal = 16.dp),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        itemsIndexed(monthNames) { index, name ->
                            val isSelected = index == selectedMonth
                            Box(
                                modifier = Modifier
                                    .clip(RoundedCornerShape(20.dp))
                                    .background(
                                        if (isSelected) YellowPrimary
                                        else MaterialTheme.colorScheme.outline.copy(alpha = 0.1f)
                                    )
                                    .clickable { selectedMonth = index }
                                    .padding(horizontal = 16.dp, vertical = 6.dp),
                                contentAlignment = Alignment.Center
                            ) {
                                Text(
                                    text = name,
                                    fontSize = 13.sp,
                                    fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Normal,
                                    color = if (isSelected) Color.Black else onSurfaceVariant
                                )
                            }
                        }
                    }
                }
            }

            when {
                isLoading -> {
                    Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                        CircularProgressIndicator(color = YellowPrimary)
                    }
                }

                filteredOrders.isEmpty() -> {
                    Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                        Column(horizontalAlignment = Alignment.CenterHorizontally) {
                            Icon(
                                Icons.Default.ReceiptLong,
                                null,
                                modifier = Modifier.size(64.dp),
                                tint = outlineVariant
                            )
                            Spacer(modifier = Modifier.height(12.dp))
                            Text(
                                "Belum ada pesanan di ${monthNames[selectedMonth]}",
                                color = onSurfaceVariant
                            )
                        }
                    }
                }

                else -> {
                    LazyColumn(
                        modifier = Modifier.fillMaxSize(),
                        contentPadding = PaddingValues(16.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        groupedOrders.forEach { (dayLabel, dayOrders) ->
                            item {
                                Text(
                                    text = dayLabel,
                                    fontSize = 13.sp,
                                    fontWeight = FontWeight.Bold,
                                    color = onSurfaceVariant,
                                    modifier = Modifier.padding(vertical = 4.dp)
                                )
                            }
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
}

fun isSameDay(a: Calendar, b: Calendar): Boolean =
    a.get(Calendar.YEAR) == b.get(Calendar.YEAR) &&
            a.get(Calendar.DAY_OF_YEAR) == b.get(Calendar.DAY_OF_YEAR)

fun groupItemsByCanteen(items: List<CartItem>): Map<String, List<CartItem>> {
    return items.groupBy { it.canteenId }
}

@Composable
fun BuyerOrderCard(order: Order) {

    val surfaceColor = MaterialTheme.colorScheme.surface
    val onSurfaceColor = MaterialTheme.colorScheme.onSurface
    val onSurfaceVariant = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.6f)
    val dividerColor = MaterialTheme.colorScheme.outline.copy(alpha = 0.2f)

    val dateFormat = remember { SimpleDateFormat("HH:mm", Locale("id")) }

    val (statusLabel, statusColor, statusBgColor) = when (order.status) {
        "pending" -> Triple("Menunggu Konfirmasi", Color(0xFFFFA000), Color(0xFFFFF8E1))
        "processing", "diproses" -> Triple("Sedang Diproses", Color(0xFF2196F3), Color(0xFFE3F2FD))
        "done", "completed", "selesai" -> Triple("Selesai", GreenSuccess, Color(0xFFE8F5E9))
        else -> Triple(order.status, onSurfaceVariant, dividerColor)
    }

    val groupedItems = remember(order.items) { groupItemsByCanteen(order.items) }

    Card(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(16.dp),
        colors = CardDefaults.cardColors(containerColor = surfaceColor),
        elevation = CardDefaults.cardElevation(2.dp)
    ) {
        Column(modifier = Modifier.padding(16.dp)) {

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Card(
                    shape = RoundedCornerShape(8.dp),
                    colors = CardDefaults.cardColors(containerColor = statusBgColor)
                ) {
                    Text(
                        text = statusLabel,
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp),
                        fontSize = 10.sp,
                        fontWeight = FontWeight.Bold,
                        color = statusColor
                    )
                }
                Text(
                    dateFormat.format(Date(order.createdAt)),
                    fontSize = 11.sp,
                    color = onSurfaceVariant
                )
            }

            Spacer(modifier = Modifier.height(16.dp))

            groupedItems.forEach { (canteenId, items) ->
                val canteenName = items.firstOrNull()?.canteenName ?: "Kantin"
                val subtotal = items.sumOf { it.price * it.quantity }

                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier.padding(bottom = 8.dp)
                ) {
                    Icon(
                        Icons.Default.Store,
                        null,
                        modifier = Modifier.size(16.dp),
                        tint = YellowPrimary
                    )
                    Spacer(modifier = Modifier.width(6.dp))
                    Text(
                        text = canteenName,
                        fontSize = 14.sp,
                        fontWeight = FontWeight.Bold,
                        color = YellowPrimary
                    )
                }

                items.forEach { item ->
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(vertical = 3.dp, horizontal = 4.dp),
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Text(
                            "${item.quantity}x ${item.name}",
                            fontSize = 13.sp,
                            color = onSurfaceColor,
                            modifier = Modifier.weight(1f)
                        )
                        Text(
                            "Rp ${NumberFormat.getNumberInstance(Locale("id")).format(item.price * item.quantity)}",
                            fontSize = 13.sp,
                            color = onSurfaceVariant
                        )
                    }
                }

                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(vertical = 4.dp, horizontal = 4.dp),
                    horizontalArrangement = Arrangement.End
                ) {
                    Text(
                        "Subtotal: Rp ${NumberFormat.getNumberInstance(Locale("id")).format(subtotal)}",
                        fontSize = 12.sp,
                        fontWeight = FontWeight.Medium,
                        color = onSurfaceVariant
                    )
                }

                if (canteenId != groupedItems.keys.last()) {
                    Spacer(modifier = Modifier.height(8.dp))
                    HorizontalDivider(
                        color = dividerColor,
                        thickness = 1.dp,
                        modifier = Modifier.padding(horizontal = 4.dp)
                    )
                    Spacer(modifier = Modifier.height(8.dp))
                }
            }

            Spacer(modifier = Modifier.height(12.dp))
            HorizontalDivider(color = dividerColor, thickness = 1.dp)
            Spacer(modifier = Modifier.height(12.dp))

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text("Total Pembayaran", fontSize = 12.sp, color = onSurfaceVariant)
                Text(
                    "Rp ${NumberFormat.getNumberInstance(Locale("id")).format(order.totalPrice)}",
                    fontWeight = FontWeight.ExtraBold,
                    fontSize = 16.sp,
                    color = onSurfaceColor
                )
            }
        }
    }
}