package com.example.canteen.ui.screen.seller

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
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.navigation.NavController
import androidx.navigation.compose.rememberNavController
import com.example.canteen.data.Order
import com.example.canteen.data.repository.FirebaseRepository
import com.example.canteen.ui.component.SellerBottomNavBar
import com.example.canteen.ui.theme.*
import kotlinx.coroutines.launch
import java.text.NumberFormat
import java.text.SimpleDateFormat
import java.util.*

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun SellerOrderHistoryScreen(navController: NavController) {

    val bgColor = MaterialTheme.colorScheme.background
    val surfaceColor = MaterialTheme.colorScheme.surface
    val onSurfaceColor = MaterialTheme.colorScheme.onSurface
    val onSurfaceVariant = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.6f)
    val outlineVariant = MaterialTheme.colorScheme.outline.copy(alpha = 0.2f)

    val context = LocalContext.current
    val repository = remember { FirebaseRepository(context) }
    val scope = rememberCoroutineScope()

    var orders by remember { mutableStateOf<List<Order>>(emptyList()) }
    var isLoading by remember { mutableStateOf(true) }
    var errorMsg by remember { mutableStateOf<String?>(null) }

    val currentMonth = remember { Calendar.getInstance().get(Calendar.MONTH) }
    val currentYear = remember { Calendar.getInstance().get(Calendar.YEAR) }
    var selectedMonth by remember { mutableStateOf(currentMonth) }

    val monthRowState = rememberLazyListState()

    val monthNames = listOf(
        "Jan", "Feb", "Mar", "Apr", "Mei", "Jun",
        "Jul", "Agu", "Sep", "Okt", "Nov", "Des"
    )

    // Filter order berdasarkan bulan yang dipilih
    val filteredOrders by remember(orders, selectedMonth) {
        derivedStateOf {
            orders.filter { order ->
                val cal = Calendar.getInstance().apply { timeInMillis = order.createdAt }
                cal.get(Calendar.MONTH) == selectedMonth &&
                        cal.get(Calendar.YEAR) == currentYear
            }
        }
    }

    // Grouping per hari untuk bulan yang dipilih
    val groupedOrders: Map<String, List<Order>> = remember(filteredOrders) {
        val today = Calendar.getInstance()
        val yesterday = Calendar.getInstance().apply { add(Calendar.DAY_OF_YEAR, -1) }
        val sdf = SimpleDateFormat("dd MMM yyyy", Locale("id", "ID"))

        filteredOrders
            .sortedByDescending { it.createdAt }
            .groupBy { order ->
                val orderCal = Calendar.getInstance().apply { timeInMillis = order.createdAt }
                when {
                    isSameDaySeller(orderCal, today) -> "Hari ini"
                    isSameDaySeller(orderCal, yesterday) -> "Kemarin"
                    else -> sdf.format(Date(order.createdAt))
                }
            }
    }

    // StatCard ngitung dari bulan yang dipilih saja
    val totalRevenue by remember(filteredOrders) {
        derivedStateOf { filteredOrders.sumOf { it.totalPrice } }
    }
    val totalItems by remember(filteredOrders) {
        derivedStateOf { filteredOrders.size }
    }

    LaunchedEffect(Unit) {
        scope.launch {
            isLoading = true
            val userResult = repository.getCurrentUser()
            userResult.onSuccess { user ->
                repository.getCanteenByOwnerId(user.id).onSuccess { canteen ->
                    if (canteen != null) {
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
        // Scroll ke bulan sekarang
        monthRowState.animateScrollToItem(currentMonth)
    }

    Scaffold(
        topBar = {
            TopAppBar(
                title = {
                    Text(
                        "Riwayat Pesanan",
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                },
                navigationIcon = {
                    IconButton(onClick = { navController.popBackStack() }) {
                        Icon(Icons.Default.ArrowBack, null, tint = MaterialTheme.colorScheme.onSurface)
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
                        Icon(
                            Icons.Default.ErrorOutline, null,
                            modifier = Modifier.size(64.dp),
                            tint = RedError
                        )
                        Spacer(Modifier.height(12.dp))
                        Text(errorMsg ?: "Terjadi kesalahan", color = onSurfaceVariant)
                    }
                }
            }

            else -> {
                Column(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(padding)
                ) {
                    // Month filter row
                    Surface(
                        modifier = Modifier.fillMaxWidth(),
                        color = surfaceColor,
                        shadowElevation = 1.dp
                    ) {
                        LazyRow(
                            state = monthRowState,
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(vertical = 12.dp),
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

                    if (filteredOrders.isEmpty()) {
                        Box(Modifier.fillMaxSize(), Alignment.Center) {
                            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                                Icon(
                                    Icons.Default.History, null,
                                    modifier = Modifier.size(64.dp),
                                    tint = outlineVariant
                                )
                                Spacer(Modifier.height(12.dp))
                                Text(
                                    "Belum ada pesanan di ${monthNames[selectedMonth]}",
                                    color = onSurfaceVariant,
                                    fontSize = 16.sp
                                )
                            }
                        }
                    } else {
                        LazyColumn(
                            modifier = Modifier.fillMaxSize(),
                            contentPadding = PaddingValues(16.dp),
                            verticalArrangement = Arrangement.spacedBy(12.dp)
                        ) {
                            // StatCards — ngitung dari bulan dipilih
                            item {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                                ) {
                                    StatCard(
                                        modifier = Modifier.weight(1f),
                                        icon = Icons.Default.Receipt,
                                        label = "Total Pesanan",
                                        value = "$totalItems pesanan"
                                    )
                                    StatCard(
                                        modifier = Modifier.weight(1f),
                                        icon = Icons.Default.AttachMoney,
                                        label = "Pendapatan ${monthNames[selectedMonth]}",
                                        value = "Rp ${
                                            NumberFormat.getNumberInstance(Locale("id"))
                                                .format(totalRevenue)
                                        }"
                                    )
                                }
                                Spacer(Modifier.height(4.dp))
                            }

                            // Order cards per hari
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
                                    SellerOrderHistoryCard(order = order)
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}

private fun isSameDaySeller(a: Calendar, b: Calendar): Boolean =
    a.get(Calendar.YEAR) == b.get(Calendar.YEAR) &&
            a.get(Calendar.DAY_OF_YEAR) == b.get(Calendar.DAY_OF_YEAR)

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
fun SellerOrderHistoryCard(order: Order) {
    val surfaceColor = MaterialTheme.colorScheme.surface
    val onSurfaceColor = MaterialTheme.colorScheme.onSurface
    val onSurfaceVariant = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.6f)
    val outlineVariant = MaterialTheme.colorScheme.outline.copy(alpha = 0.2f)

    val dateFormat = remember { SimpleDateFormat("HH:mm", Locale("id")) }
    val formattedTime = dateFormat.format(Date(order.createdAt))

    Card(
        shape = RoundedCornerShape(16.dp),
        colors = CardDefaults.cardColors(containerColor = surfaceColor),
        elevation = CardDefaults.cardElevation(2.dp),
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(modifier = Modifier.padding(16.dp)) {

            // Header: nama pembeli + waktu + status
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(
                        Icons.Default.Person, null,
                        modifier = Modifier.size(16.dp),
                        tint = onSurfaceVariant
                    )
                    Spacer(Modifier.width(4.dp))
                    Text(
                        order.userName,
                        fontWeight = FontWeight.Bold,
                        fontSize = 14.sp,
                        color = onSurfaceColor
                    )
                }
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Text(formattedTime, fontSize = 11.sp, color = onSurfaceVariant)
                    Card(
                        shape = RoundedCornerShape(8.dp),
                        colors = CardDefaults.cardColors(
                            containerColor = Color(0xFF4CAF50).copy(alpha = 0.1f)
                        )
                    ) {
                        Text(
                            "✅ Selesai",
                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp),
                            fontSize = 10.sp,
                            fontWeight = FontWeight.Bold,
                            color = Color(0xFF4CAF50)
                        )
                    }
                }
            }

            Spacer(Modifier.height(12.dp))
            HorizontalDivider(color = outlineVariant)
            Spacer(Modifier.height(12.dp))

            // Semua item dalam order ini
            order.items.forEach { item ->
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(vertical = 2.dp),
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
                        color = onSurfaceVariant,
                        fontWeight = FontWeight.Medium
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
                    fontWeight = FontWeight.Bold,
                    fontSize = 16.sp,
                    color = YellowPrimary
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