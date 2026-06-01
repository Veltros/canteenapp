package com.example.canteen.ui.screen.buyer

import android.widget.Toast
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Store
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.navigation.NavController
import coil.compose.rememberAsyncImagePainter
import com.example.canteen.data.CartItem
import com.example.canteen.data.repository.FirebaseRepository
import com.example.canteen.ui.component.BottomNavBar
import com.example.canteen.ui.theme.*
import kotlinx.coroutines.launch

@Composable
fun CartScreen(navController: NavController) {
    val context = LocalContext.current
    val repository = remember { FirebaseRepository(context) }
    val scope = rememberCoroutineScope()

    val bgColor = MaterialTheme.colorScheme.background
    val surfaceColor = MaterialTheme.colorScheme.surface
    val onSurfaceColor = MaterialTheme.colorScheme.onSurface
    val onSurfaceVariant = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.6f)
    val dividerColor = MaterialTheme.colorScheme.outline.copy(alpha = 0.2f)

    var cartItems by remember { mutableStateOf<List<CartItem>>(emptyList()) }
    var isLoading by remember { mutableStateOf(true) }
    var cartCount by remember { mutableStateOf(0) }
    var isCheckingOut by remember { mutableStateOf(false) }

    LaunchedEffect(Unit) {
        scope.launch {
            val userResult = repository.getCurrentUser()
            userResult.onSuccess { user ->
                repository.getCartItems(user.id).onSuccess {
                    cartItems = it
                    cartCount = it.sumOf { item -> item.quantity }
                }
            }
            isLoading = false
        }
    }

    val groupedItems = remember(cartItems) {
        cartItems.groupBy { it.canteenId }
    }

    val totalPrice = cartItems.sumOf { it.price * it.quantity }

    Scaffold(
        topBar = {
            Surface(
                modifier = Modifier.fillMaxWidth(),
                color = surfaceColor,
                shadowElevation = 1.dp
            ) {
                Text(
                    text = "Keranjang",
                    fontSize = 18.sp,
                    fontWeight = FontWeight.Bold,
                    color = onSurfaceColor,
                    modifier = Modifier.padding(16.dp)
                )
            }
        },
        bottomBar = {
            BottomNavBar(navController = navController, currentRoute = "cart", cartCount = cartCount)
        },
        containerColor = bgColor
    ) { paddingValues ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(paddingValues)
        ) {
            if (isLoading || isCheckingOut) {
                Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                    CircularProgressIndicator(color = YellowPrimary)
                }
            } else if (cartItems.isEmpty()) {
                Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                    Text("Keranjang kosong 😔", color = onSurfaceVariant, fontSize = 16.sp)
                }
            } else {
                LazyColumn(
                    modifier = Modifier.weight(1f),
                    contentPadding = PaddingValues(horizontal = 16.dp, vertical = 8.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    groupedItems.forEach { (canteenId, items) ->
                        val canteenName = items.firstOrNull()?.canteenName ?: "Kantin"
                        val subtotal = items.sumOf { it.price * it.quantity }

                        item {
                            Card(
                                modifier = Modifier.fillMaxWidth(),
                                shape = RoundedCornerShape(16.dp),
                                colors = CardDefaults.cardColors(containerColor = surfaceColor),
                                elevation = CardDefaults.cardElevation(2.dp)
                            ) {
                                Column(modifier = Modifier.padding(16.dp)) {

                                    Row(
                                        verticalAlignment = Alignment.CenterVertically,
                                        modifier = Modifier.padding(bottom = 12.dp)
                                    ) {
                                        Icon(
                                            Icons.Default.Store,
                                            null,
                                            modifier = Modifier.size(18.dp),
                                            tint = YellowPrimary
                                        )
                                        Spacer(modifier = Modifier.width(6.dp))
                                        Text(
                                            text = canteenName,
                                            fontSize = 15.sp,
                                            fontWeight = FontWeight.Bold,
                                            color = YellowPrimary
                                        )
                                    }

                                    items.forEach { item ->
                                        CartItemCard(
                                            item = item,
                                            onIncrease = {
                                                scope.launch {
                                                    val userId = repository.getCurrentUserId() ?: return@launch
                                                    val newQty = item.quantity + 1
                                                    repository.updateCartQuantity(userId, item.id, newQty)
                                                    cartItems = cartItems.map {
                                                        if (it.id == item.id) it.copy(quantity = newQty) else it
                                                    }
                                                    cartCount = cartItems.sumOf { it.quantity }
                                                }
                                            },
                                            onDecrease = {
                                                scope.launch {
                                                    val userId = repository.getCurrentUserId() ?: return@launch
                                                    if (item.quantity > 1) {
                                                        val newQty = item.quantity - 1
                                                        repository.updateCartQuantity(userId, item.id, newQty)
                                                        cartItems = cartItems.map {
                                                            if (it.id == item.id) it.copy(quantity = newQty) else it
                                                        }
                                                    } else {
                                                        repository.removeFromCart(userId, item.id)
                                                        cartItems = cartItems.filter { it.id != item.id }
                                                    }
                                                    cartCount = cartItems.sumOf { it.quantity }
                                                }
                                            },
                                            onRemove = {
                                                scope.launch {
                                                    val userId = repository.getCurrentUserId() ?: return@launch
                                                    repository.removeFromCart(userId, item.id)
                                                    cartItems = cartItems.filter { it.id != item.id }
                                                    cartCount = cartItems.sumOf { it.quantity }
                                                    Toast.makeText(context, "Dihapus", Toast.LENGTH_SHORT).show()
                                                }
                                            }
                                        )

                                        if (item != items.last()) {
                                            HorizontalDivider(
                                                color = dividerColor,
                                                thickness = 1.dp,
                                                modifier = Modifier.padding(vertical = 8.dp)
                                            )
                                        }
                                    }

                                    Spacer(modifier = Modifier.height(8.dp))
                                    HorizontalDivider(color = dividerColor, thickness = 1.dp)
                                    Spacer(modifier = Modifier.height(8.dp))

                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.End
                                    ) {
                                        Text(
                                            "Subtotal: Rp ${String.format("%,d", subtotal).replace(',', '.')}",
                                            fontSize = 13.sp,
                                            fontWeight = FontWeight.Medium,
                                            color = onSurfaceVariant
                                        )
                                    }
                                }
                            }
                        }
                    }
                }

                // Info jumlah kantin jika lebih dari 1
                if (groupedItems.size > 1) {
                    Surface(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 16.dp),
                        color = YellowPrimary.copy(alpha = 0.12f),
                        shape = RoundedCornerShape(8.dp)
                    ) {
                        Text(
                            text = "ℹ️ Pesananmu dari ${groupedItems.size} kantin akan dibuat terpisah",
                            fontSize = 12.sp,
                            color = onSurfaceVariant,
                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp)
                        )
                    }
                    Spacer(modifier = Modifier.height(8.dp))
                }

                Card(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(16.dp),
                    shape = RoundedCornerShape(16.dp),
                    colors = CardDefaults.cardColors(containerColor = surfaceColor)
                ) {
                    Column(modifier = Modifier.padding(16.dp)) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Text("Total", fontWeight = FontWeight.SemiBold, fontSize = 16.sp, color = onSurfaceColor)
                            Text(
                                "Rp ${String.format("%,d", totalPrice).replace(',', '.')}",
                                fontWeight = FontWeight.Bold,
                                fontSize = 18.sp,
                                color = YellowPrimary
                            )
                        }
                        Spacer(modifier = Modifier.height(12.dp))
                        Button(
                            onClick = {
                                scope.launch {
                                    isCheckingOut = true
                                    try {
                                        repository.getCurrentUser().onSuccess { user ->
                                            // createOrder sekarang return Result<List<String>>
                                            repository.createOrder(user.id, user.name, cartItems, totalPrice)
                                                .onSuccess { orderIds ->
                                                    repository.clearCart(user.id)
                                                    cartItems = emptyList()
                                                    cartCount = 0
                                                    val msg = if (orderIds.size > 1)
                                                        "Pesanan berhasil! (${orderIds.size} kantin)"
                                                    else
                                                        "Pesanan berhasil dibuat!"
                                                    Toast.makeText(context, msg, Toast.LENGTH_SHORT).show()
                                                    navController.navigate("orders") {
                                                        popUpTo("cart") { inclusive = true }
                                                    }
                                                }
                                                .onFailure {
                                                    Toast.makeText(context, "Gagal: ${it.message}", Toast.LENGTH_SHORT).show()
                                                }
                                        }.onFailure {
                                            Toast.makeText(context, "User tidak ditemukan", Toast.LENGTH_SHORT).show()
                                        }
                                    } finally {
                                        isCheckingOut = false
                                    }
                                }
                            },
                            modifier = Modifier.fillMaxWidth(),
                            colors = ButtonDefaults.buttonColors(containerColor = YellowPrimary, contentColor = Black),
                            shape = RoundedCornerShape(12.dp)
                        ) {
                            Text("Checkout", fontWeight = FontWeight.Bold)
                        }
                    }
                }
            }
        }
    }
}

@Composable
fun CartItemCard(
    item: CartItem,
    onIncrease: () -> Unit,
    onDecrease: () -> Unit,
    onRemove: () -> Unit
) {
    val onSurfaceColor = MaterialTheme.colorScheme.onSurface
    val inputBg = MaterialTheme.colorScheme.outline.copy(alpha = 0.15f)

    Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically
    ) {
        if (item.imageUrl.isNotEmpty()) {
            Image(
                painter = rememberAsyncImagePainter(item.imageUrl),
                contentDescription = null,
                modifier = Modifier
                    .size(48.dp)
                    .background(inputBg, RoundedCornerShape(8.dp)),
                contentScale = ContentScale.Crop
            )
        } else {
            Box(
                modifier = Modifier
                    .size(48.dp)
                    .background(inputBg, RoundedCornerShape(8.dp)),
                contentAlignment = Alignment.Center
            ) {
                Text("No img", fontSize = 9.sp, color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.4f))
            }
        }

        Spacer(modifier = Modifier.width(10.dp))

        Column(modifier = Modifier.weight(1f)) {
            Text(item.name, fontWeight = FontWeight.Medium, fontSize = 13.sp, color = onSurfaceColor)
            Text(
                "Rp ${String.format("%,d", item.price).replace(',', '.')}",
                color = YellowPrimary,
                fontSize = 13.sp,
                fontWeight = FontWeight.SemiBold
            )
        }

        Row(verticalAlignment = Alignment.CenterVertically) {
            IconButton(onClick = onDecrease, modifier = Modifier.size(28.dp)) {
                Text("-", fontWeight = FontWeight.Bold, fontSize = 14.sp, color = onSurfaceColor)
            }
            Text(
                "${item.quantity}",
                fontWeight = FontWeight.Bold,
                fontSize = 14.sp,
                color = onSurfaceColor,
                modifier = Modifier.padding(horizontal = 4.dp)
            )
            IconButton(onClick = onIncrease, modifier = Modifier.size(28.dp)) {
                Text("+", fontWeight = FontWeight.Bold, fontSize = 14.sp, color = onSurfaceColor)
            }
        }

        IconButton(onClick = onRemove, modifier = Modifier.size(32.dp)) {
            Icon(Icons.Default.Delete, contentDescription = "Hapus", tint = RedError, modifier = Modifier.size(18.dp))
        }
    }
}