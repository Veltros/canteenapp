package com.example.canteen.ui.screen.buyer

import android.widget.Toast
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.navigation.NavController
import coil.compose.rememberAsyncImagePainter
import com.example.canteen.data.repository.FirebaseRepository
import com.example.canteen.data.MenuItem
import com.example.canteen.ui.theme.*
import kotlinx.coroutines.launch
import java.text.NumberFormat
import java.util.*

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun MenuDetailScreen(
    navController: NavController,
    menuId: String
) {
    val context = LocalContext.current
    val repository = remember { FirebaseRepository(context) }
    val scope = rememberCoroutineScope()

    var menuItem by remember { mutableStateOf<MenuItem?>(null) }
    var userRole by remember { mutableStateOf("buyer") }
    var quantity by remember { mutableStateOf(1) }
    var isLoading by remember { mutableStateOf(true) }

    val bgColor = MaterialTheme.colorScheme.background
    val surfaceColor = MaterialTheme.colorScheme.surface
    val onSurfaceColor = MaterialTheme.colorScheme.onSurface
    val onSurfaceVariant = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.6f)
    val outlineColor = MaterialTheme.colorScheme.outline.copy(alpha = 0.3f)

    LaunchedEffect(Unit) {
        scope.launch {
            repository.getCurrentUser().onSuccess { user ->
                userRole = user.role
            }
            val result = repository.getMenuById(menuId)
            result.onSuccess { menuItem = it }
            isLoading = false
        }
    }

    Scaffold(
        topBar = {
            TopAppBar(
                title = {
                    Text(
                        text = if (isLoading) "Detail Menu" else (menuItem?.name ?: "Detail Menu"),
                        fontWeight = FontWeight.Bold,
                        fontSize = 18.sp,
                        maxLines = 1,
                        color = onSurfaceColor
                    )
                },
                navigationIcon = {
                    IconButton(onClick = { navController.popBackStack() }) {
                        Icon(Icons.Default.ArrowBack, "Kembali", tint = onSurfaceColor)
                    }
                },
                colors = TopAppBarDefaults.topAppBarColors(containerColor = surfaceColor)
            )
        },
        containerColor = bgColor
    ) { innerPadding ->

        when {
            isLoading -> {
                Box(
                    modifier = Modifier.fillMaxSize().padding(innerPadding),
                    contentAlignment = Alignment.Center
                ) {
                    CircularProgressIndicator(color = YellowPrimary)
                }
            }

            menuItem == null -> {
                Box(
                    modifier = Modifier.fillMaxSize().padding(innerPadding),
                    contentAlignment = Alignment.Center
                ) {
                    Column(horizontalAlignment = Alignment.CenterHorizontally) {
                        Icon(
                            Icons.Default.NoFood, null,
                            modifier = Modifier.size(64.dp), tint = outlineColor
                        )
                        Spacer(modifier = Modifier.height(12.dp))
                        Text("Menu tidak ditemukan", color = onSurfaceVariant, fontSize = 16.sp)
                    }
                }
            }

            else -> {
                val item = menuItem!!

                Column(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(innerPadding)
                        .verticalScroll(rememberScrollState())
                ) {
                    // 🖼️ Gambar Menu
                    Box(
                        modifier = Modifier.fillMaxWidth().height(280.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        if (item.imageUrl.isNotEmpty()) {
                            Image(
                                painter = rememberAsyncImagePainter(item.imageUrl),
                                contentDescription = item.name,
                                modifier = Modifier.fillMaxSize(),
                                contentScale = ContentScale.Crop
                            )
                        } else {
                            Icon(
                                Icons.Default.Fastfood, null,
                                modifier = Modifier.size(80.dp), tint = outlineColor
                            )
                        }
                    }

                    // 📋 Detail
                    Card(
                        modifier = Modifier.fillMaxWidth(),
                        shape = RoundedCornerShape(topStart = 24.dp, topEnd = 24.dp),
                        colors = CardDefaults.cardColors(containerColor = surfaceColor)
                    ) {
                        Column(modifier = Modifier.padding(24.dp)) {

                            // Nama
                            Text(
                                text = item.name,
                                fontSize = 22.sp,
                                fontWeight = FontWeight.Bold,
                                color = onSurfaceColor
                            )

                            Spacer(modifier = Modifier.height(4.dp))

                            // Kantin
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Icon(
                                    Icons.Default.Store, null,
                                    modifier = Modifier.size(16.dp), tint = YellowPrimary
                                )
                                Spacer(modifier = Modifier.width(4.dp))
                                Text(item.canteenName, fontSize = 14.sp, color = onSurfaceVariant)
                            }

                            Spacer(modifier = Modifier.height(16.dp))

                            // Harga
                            Text(
                                text = "Rp ${NumberFormat.getNumberInstance(Locale("id")).format(item.price)}",
                                fontSize = 24.sp,
                                fontWeight = FontWeight.Bold,
                                color = YellowPrimary
                            )

                            Spacer(modifier = Modifier.height(24.dp))

                            HorizontalDivider(color = outlineColor)
                            Spacer(modifier = Modifier.height(20.dp))

                            // Quantity (hanya buyer)
                            if (userRole == "buyer") {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Text("Jumlah", fontSize = 16.sp, fontWeight = FontWeight.Medium, color = onSurfaceColor)

                                    Row(verticalAlignment = Alignment.CenterVertically) {
                                        IconButton(
                                            onClick = { if (quantity > 1) quantity-- },
                                            modifier = Modifier
                                                .size(36.dp)
                                                .clip(RoundedCornerShape(8.dp))
                                                .background(outlineColor)
                                        ) {
                                            Text("−", fontWeight = FontWeight.Bold, fontSize = 18.sp, color = onSurfaceColor)
                                        }

                                        Text(
                                            "$quantity",
                                            fontWeight = FontWeight.Bold, fontSize = 18.sp,
                                            modifier = Modifier.padding(horizontal = 20.dp),
                                            color = onSurfaceColor
                                        )

                                        IconButton(
                                            onClick = { quantity++ },
                                            modifier = Modifier
                                                .size(36.dp)
                                                .clip(RoundedCornerShape(8.dp))
                                                .background(YellowPrimary)
                                        ) {
                                            Text("+", fontWeight = FontWeight.Bold, fontSize = 18.sp, color = Color(0xFF000000))
                                        }
                                    }
                                }

                                Spacer(modifier = Modifier.height(8.dp))

                                // Total
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween
                                ) {
                                    Text("Total", fontSize = 14.sp, color = onSurfaceVariant)
                                    Text(
                                        "Rp ${NumberFormat.getNumberInstance(Locale("id")).format(item.price * quantity)}",
                                        fontWeight = FontWeight.Bold, fontSize = 14.sp, color = onSurfaceColor
                                    )
                                }

                                Spacer(modifier = Modifier.height(24.dp))

                                // Tombol
                                Button(
                                    onClick = {
                                        scope.launch {
                                            val userId = repository.getCurrentUserId()
                                            if (userId != null) {
                                                repository.addToCart(userId, item, quantity)
                                                    .onSuccess {
                                                        Toast.makeText(context, "Ditambahkan ke keranjang ✅", Toast.LENGTH_SHORT).show()
                                                        navController.popBackStack()
                                                    }
                                                    .onFailure {
                                                        Toast.makeText(context, "Gagal menambahkan", Toast.LENGTH_SHORT).show()
                                                    }
                                            } else {
                                                Toast.makeText(context, "Silakan login ulang", Toast.LENGTH_SHORT).show()
                                            }
                                        }
                                    },
                                    colors = ButtonDefaults.buttonColors(
                                        containerColor = YellowPrimary, contentColor = Color(0xFF000000)
                                    ),
                                    modifier = Modifier.fillMaxWidth().height(52.dp),
                                    shape = RoundedCornerShape(14.dp)
                                ) {
                                    Icon(Icons.Default.ShoppingCart, null, modifier = Modifier.size(18.dp))
                                    Spacer(modifier = Modifier.width(8.dp))
                                    Text(
                                        "Tambah ke Keranjang",
                                        fontWeight = FontWeight.Bold, fontSize = 15.sp
                                    )
                                }

                            } else {
                                // Info non-buyer
                                Card(
                                    shape = RoundedCornerShape(12.dp),
                                    colors = CardDefaults.cardColors(
                                        containerColor = YellowPrimary.copy(alpha = 0.1f)
                                    )
                                ) {
                                    Row(
                                        modifier = Modifier.padding(16.dp),
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Icon(Icons.Default.Info, null, tint = YellowPrimary)
                                        Spacer(modifier = Modifier.width(12.dp))
                                        Text(
                                            "Hanya akun Pembeli yang dapat melakukan pemesanan.",
                                            fontSize = 13.sp,
                                            color = onSurfaceColor
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}