package com.example.canteen.ui.screen.buyer

import android.widget.Toast
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.ArrowBack
import androidx.compose.material.icons.filled.Info
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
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

    LaunchedEffect(Unit) {
        scope.launch {
            repository.getCurrentUser().onSuccess { user ->
                userRole = user.role
            }
            val result = repository.getMenuById(menuId)
            result.onSuccess {
                menuItem = it
            }
            isLoading = false
        }
    }

    Scaffold(
        topBar = {
            TopAppBar(
                title = {
                    Text(
                        text = if (isLoading) "Detail Menu" else menuItem?.name ?: "Detail Menu",
                        fontWeight = FontWeight.Bold,
                        fontSize = 18.sp,
                        maxLines = 1
                    )
                },
                navigationIcon = {
                    IconButton(onClick = { navController.popBackStack() }) {
                        Icon(
                            imageVector = Icons.Default.ArrowBack,
                            contentDescription = "Kembali"
                        )
                    }
                },
                colors = TopAppBarDefaults.topAppBarColors(
                    containerColor = White,
                    titleContentColor = Black,
                    navigationIconContentColor = Black
                )
            )
        },
        containerColor = White
    ) { innerPadding ->

        if (isLoading) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(innerPadding),
                contentAlignment = Alignment.Center
            ) {
                CircularProgressIndicator(color = YellowPrimary)
            }
        } else {
            menuItem?.let { item ->
                Column(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(innerPadding)
                        .verticalScroll(rememberScrollState())
                ) {
                    // Gambar Menu
                    if (item.imageUrl.isNotEmpty()) {
                        Image(
                            painter = rememberAsyncImagePainter(item.imageUrl),
                            contentDescription = item.name,
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(280.dp),
                            contentScale = ContentScale.Crop
                        )
                    } else {
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(280.dp)
                                .background(GrayInput),
                            contentAlignment = Alignment.Center
                        ) {
                            Text("Tidak ada gambar", color = GrayText, fontSize = 14.sp)
                        }
                    }

                    // Konten Detail
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(24.dp)
                    ) {
                        // Nama menu
                        Text(
                            text = item.name,
                            fontSize = 24.sp,
                            fontWeight = FontWeight.Bold,
                            color = Black
                        )

                        Spacer(modifier = Modifier.height(4.dp))

                        // Nama kantin
                        Text(
                            text = item.canteenName,
                            fontSize = 14.sp,
                            color = GrayText
                        )

                        Spacer(modifier = Modifier.height(16.dp))

                        // Harga
                        Text(
                            text = "Rp ${NumberFormat.getNumberInstance(Locale("id")).format(item.price)}",
                            fontSize = 22.sp,
                            fontWeight = FontWeight.Bold,
                            color = YellowPrimary
                        )

                        Spacer(modifier = Modifier.height(28.dp))

                        // Quantity selector
                        if (userRole == "buyer") {
                            Row(
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text(
                                    text = "Jumlah:",
                                    fontSize = 16.sp,
                                    fontWeight = FontWeight.Medium,
                                    color = Black
                                )

                                Spacer(modifier = Modifier.width(16.dp))

                                // Tombol kurang
                                IconButton(
                                    onClick = { if (quantity > 1) quantity-- },
                                    modifier = Modifier
                                        .size(40.dp)
                                        .clip(RoundedCornerShape(8.dp))
                                        .background(GrayInput)
                                ) {
                                    Text(
                                        text = "−",
                                        fontSize = 22.sp,
                                        fontWeight = FontWeight.Bold,
                                        color = Black
                                    )
                                }

                                Spacer(modifier = Modifier.width(20.dp))

                                Text(
                                    text = "$quantity",
                                    fontSize = 20.sp,
                                    fontWeight = FontWeight.Bold,
                                    color = Black
                                )

                                Spacer(modifier = Modifier.width(20.dp))

                                // Tombol tambah
                                IconButton(
                                    onClick = { quantity++ },
                                    modifier = Modifier
                                        .size(40.dp)
                                        .clip(RoundedCornerShape(8.dp))
                                        .background(YellowPrimary)
                                ) {
                                    Text(
                                        text = "+",
                                        fontSize = 22.sp,
                                        fontWeight = FontWeight.Bold,
                                        color = Black
                                    )
                                }
                            }

                            Spacer(modifier = Modifier.height(32.dp))

                            // Tombol Add to Cart
                            Button(
                                onClick = {
                                    scope.launch {
                                        val userId = repository.getCurrentUserId()
                                        if (userId != null) {
                                            repository.addToCart(userId, item, quantity)
                                                .onSuccess {
                                                    Toast.makeText(
                                                        context,
                                                        "Ditambahkan ke keranjang",
                                                        Toast.LENGTH_SHORT
                                                    ).show()
                                                    navController.popBackStack()
                                                }
                                                .onFailure {
                                                    Toast.makeText(
                                                        context,
                                                        "Gagal menambahkan",
                                                        Toast.LENGTH_SHORT
                                                    ).show()
                                                }
                                        } else {
                                            Toast.makeText(
                                                context,
                                                "Silakan login ulang",
                                                Toast.LENGTH_SHORT
                                            ).show()
                                        }
                                    }
                                },
                                colors = ButtonDefaults.buttonColors(
                                    containerColor = YellowPrimary,
                                    contentColor = Black
                                ),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(56.dp),
                                shape = RoundedCornerShape(12.dp)
                            ) {
                                val formattedTotal = NumberFormat.getNumberInstance(Locale("id"))
                                    .format(item.price * quantity)
                                Text(
                                    text = "Tambah ke Keranjang — Rp $formattedTotal",
                                    fontSize = 15.sp,
                                    fontWeight = FontWeight.Bold
                                )
                            }

                        } else {
                            // Info untuk non-buyer
                            Card(
                                shape = RoundedCornerShape(12.dp),
                                colors = CardDefaults.cardColors(containerColor = GrayBg),
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Row(
                                    modifier = Modifier.padding(16.dp),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Icon(Icons.Default.Info, null, tint = GrayText)
                                    Spacer(modifier = Modifier.width(12.dp))
                                    Text(
                                        text = "Hanya akun Pembeli yang dapat melakukan pemesanan.",
                                        fontSize = 13.sp,
                                        color = GrayText
                                    )
                                }
                            }
                        }
                    }
                }
            } ?: run {
                // Menu tidak ditemukan
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(innerPadding),
                    contentAlignment = Alignment.Center
                ) {
                    Text(
                        text = "Menu tidak ditemukan.",
                        color = GrayText,
                        fontSize = 16.sp
                    )
                }
            }
        }
    }
}