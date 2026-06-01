package com.example.canteen.ui.screen.buyer

import android.content.Context
import android.widget.Toast
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.GridItemSpan
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.navigation.NavController
import coil.compose.rememberAsyncImagePainter
import com.example.canteen.data.CartItem
import com.example.canteen.data.MenuItem
import com.example.canteen.data.repository.FirebaseRepository
import com.example.canteen.ui.component.BottomNavBar
import com.example.canteen.ui.theme.*
import kotlinx.coroutines.launch

val categories = listOf("Semua", "Makanan", "Minuman", "Snack")

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun HomeScreen(navController: NavController) {

    val context = LocalContext.current
    val repository = remember { FirebaseRepository(context) }
    val scope = rememberCoroutineScope()

    val sharedPref = context.getSharedPreferences("user_session", Context.MODE_PRIVATE)
    val profileImage = sharedPref.getString("profile_image", null)

    var userName by remember { mutableStateOf("User") }
    var userInitial by remember { mutableStateOf("U") }
    var searchQuery by remember { mutableStateOf("") }
    var menuList by remember { mutableStateOf<List<MenuItem>>(emptyList()) }
    var isLoading by remember { mutableStateOf(true) }
    var cartCount by remember { mutableStateOf(0) }
    var selectedCategory by remember { mutableStateOf("Semua") }

    val isDarkMode = LocalDarkMode.current
    val toggleDarkMode = LocalOnDarkModeToggle.current

    val bgColor = MaterialTheme.colorScheme.background
    val surfaceColor = MaterialTheme.colorScheme.surface
    val onSurfaceColor = MaterialTheme.colorScheme.onSurface
    val onSurfaceVariant = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.6f)

    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    var selectedItem by remember { mutableStateOf<MenuItem?>(null) }
    var sheetQuantity by remember { mutableStateOf(1) }
    var isAddingToCart by remember { mutableStateOf(false) }
    var isCheckingOut by remember { mutableStateOf(false) }

    LaunchedEffect(Unit) {
        scope.launch {
            repository.getCurrentUser().onSuccess { user ->
                userName = user.name
                userInitial = user.name.firstOrNull()?.uppercase() ?: "U"
                repository.getCartCount(user.id).onSuccess { cartCount = it }
            }
            repository.getAllMenu().onSuccess { menuList = it }
            isLoading = false
        }
    }

    val filteredMenu = remember(menuList, searchQuery, selectedCategory) {
        menuList.filter { item ->
            val matchSearch = item.name.contains(searchQuery, ignoreCase = true)
            val matchCategory = when (selectedCategory) {
                "Semua" -> true
                "Makanan" -> item.category.equals("makanan", ignoreCase = true) ||
                        item.category.equals("food", ignoreCase = true)
                "Minuman" -> item.category.equals("minuman", ignoreCase = true) ||
                        item.category.equals("drink", ignoreCase = true)
                "Snack" -> item.category.equals("snack", ignoreCase = true)
                else -> true
            }
            matchSearch && matchCategory
        }
    }

    val newestMenu = remember(menuList) { menuList.firstOrNull() }

    // ── Bottom Sheet ──────────────────────────────────────────────────────────
    selectedItem?.let { item ->
        ModalBottomSheet(
            onDismissRequest = { selectedItem = null; sheetQuantity = 1 },
            sheetState = sheetState,
            containerColor = surfaceColor,
            shape = RoundedCornerShape(topStart = 20.dp, topEnd = 20.dp)
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 24.dp)
                    .padding(bottom = 32.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    if (item.imageUrl.isNotEmpty()) {
                        Image(
                            painter = rememberAsyncImagePainter(item.imageUrl),
                            contentDescription = item.name,
                            modifier = Modifier
                                .size(64.dp)
                                .clip(RoundedCornerShape(12.dp)),
                            contentScale = ContentScale.Crop
                        )
                    } else {
                        Box(
                            modifier = Modifier
                                .size(64.dp)
                                .clip(RoundedCornerShape(12.dp))
                                .background(bgColor),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(Icons.Default.Fastfood, null, tint = YellowPrimary)
                        }
                    }
                    Spacer(modifier = Modifier.width(16.dp))
                    Column {
                        Text(item.name, fontWeight = FontWeight.Bold, fontSize = 16.sp, color = onSurfaceColor)
                        Text(item.canteenName, fontSize = 12.sp, color = onSurfaceVariant)
                        Text(
                            "Rp ${String.format("%,d", item.price).replace(',', '.')}",
                            color = YellowPrimary, fontWeight = FontWeight.Bold, fontSize = 14.sp
                        )
                    }
                }

                Spacer(modifier = Modifier.height(24.dp))
                HorizontalDivider(color = MaterialTheme.colorScheme.outline.copy(alpha = 0.3f))
                Spacer(modifier = Modifier.height(20.dp))

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text("Jumlah", fontWeight = FontWeight.Medium, fontSize = 15.sp, color = onSurfaceColor)
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        IconButton(
                            onClick = { if (sheetQuantity > 1) sheetQuantity-- },
                            modifier = Modifier
                                .size(36.dp)
                                .background(MaterialTheme.colorScheme.outline.copy(alpha = 0.2f), RoundedCornerShape(8.dp))
                        ) {
                            Text("−", fontWeight = FontWeight.Bold, fontSize = 18.sp, color = onSurfaceColor)
                        }
                        Text(
                            "$sheetQuantity",
                            fontWeight = FontWeight.Bold, fontSize = 18.sp,
                            modifier = Modifier.padding(horizontal = 20.dp),
                            color = onSurfaceColor
                        )
                        IconButton(
                            onClick = { sheetQuantity++ },
                            modifier = Modifier
                                .size(36.dp)
                                .background(YellowPrimary, RoundedCornerShape(8.dp))
                        ) {
                            Text("+", fontWeight = FontWeight.Bold, fontSize = 18.sp, color = Black)
                        }
                    }
                }

                Spacer(modifier = Modifier.height(8.dp))

                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                    Text("Total", fontSize = 14.sp, color = onSurfaceVariant)
                    Text(
                        "Rp ${String.format("%,d", item.price * sheetQuantity).replace(',', '.')}",
                        fontWeight = FontWeight.Bold, fontSize = 14.sp, color = onSurfaceColor
                    )
                }

                Spacer(modifier = Modifier.height(24.dp))

                // Tambah ke Keranjang
                Button(
                    onClick = {
                        scope.launch {
                            isAddingToCart = true
                            val userId = repository.getCurrentUserId()
                            if (userId != null) {
                                repository.addToCart(userId, item, sheetQuantity)
                                    .onSuccess {
                                        cartCount += sheetQuantity
                                        Toast.makeText(context, "Ditambahkan ke keranjang", Toast.LENGTH_SHORT).show()
                                        selectedItem = null
                                        sheetQuantity = 1
                                    }
                                    .onFailure {
                                        Toast.makeText(context, "Gagal menambahkan", Toast.LENGTH_SHORT).show()
                                    }
                            }
                            isAddingToCart = false
                        }
                    },
                    enabled = !isAddingToCart && !isCheckingOut,
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(50.dp),
                    colors = ButtonDefaults.buttonColors(
                        containerColor = MaterialTheme.colorScheme.outline.copy(alpha = 0.2f),
                        contentColor = onSurfaceColor
                    ),
                    shape = RoundedCornerShape(12.dp)
                ) {
                    if (isAddingToCart) {
                        CircularProgressIndicator(modifier = Modifier.size(18.dp), color = onSurfaceColor, strokeWidth = 2.dp)
                    } else {
                        Icon(Icons.Default.ShoppingCart, null, modifier = Modifier.size(16.dp))
                        Spacer(modifier = Modifier.width(8.dp))
                        Text("Tambah ke Keranjang", fontWeight = FontWeight.Bold, fontSize = 14.sp)
                    }
                }

                Spacer(modifier = Modifier.height(10.dp))

                // Checkout Sekarang — single item, 1 kantin, langsung buat 1 order
                Button(
                    onClick = {
                        scope.launch {
                            isCheckingOut = true
                            try {
                                repository.getCurrentUser().onSuccess { user ->
                                    val orderItems = listOf(
                                        CartItem(
                                            menuId = item.id,
                                            name = item.name,
                                            price = item.price,
                                            quantity = sheetQuantity,
                                            imageUrl = item.imageUrl,
                                            canteenId = item.canteenId,
                                            canteenName = item.canteenName
                                        )
                                    )
                                    val total = item.price * sheetQuantity
                                    // Return sekarang Result<List<String>>, tapi di sini pasti 1 item = 1 order
                                    repository.createOrder(user.id, user.name, orderItems, total)
                                        .onSuccess {
                                            Toast.makeText(context, "Pesanan berhasil!", Toast.LENGTH_SHORT).show()
                                            selectedItem = null
                                            sheetQuantity = 1
                                            navController.navigate("orders")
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
                    enabled = !isCheckingOut && !isAddingToCart,
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(50.dp),
                    colors = ButtonDefaults.buttonColors(containerColor = YellowPrimary, contentColor = Black),
                    shape = RoundedCornerShape(12.dp)
                ) {
                    if (isCheckingOut) {
                        CircularProgressIndicator(modifier = Modifier.size(18.dp), color = Black, strokeWidth = 2.dp)
                    } else {
                        Icon(Icons.Default.ShoppingBag, null, modifier = Modifier.size(16.dp))
                        Spacer(modifier = Modifier.width(8.dp))
                        Text("Checkout Sekarang", fontWeight = FontWeight.Bold, fontSize = 14.sp)
                    }
                }
            }
        }
    }

    Scaffold(
        bottomBar = {
            BottomNavBar(navController = navController, currentRoute = "home", cartCount = cartCount)
        }
    ) { paddingValues ->

        Column(
            modifier = Modifier
                .fillMaxSize()
                .background(bgColor)
                .padding(paddingValues)
        ) {
            // ── Top Bar ───────────────────────────────────────────
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .background(surfaceColor)
                    .statusBarsPadding()
                    .padding(horizontal = 16.dp, vertical = 12.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Box(
                        modifier = Modifier
                            .size(40.dp)
                            .clip(CircleShape)
                            .background(YellowPrimary),
                        contentAlignment = Alignment.Center
                    ) {
                        if (!profileImage.isNullOrEmpty()) {
                            Image(
                                painter = rememberAsyncImagePainter(profileImage),
                                contentDescription = "Foto Profil",
                                modifier = Modifier
                                    .size(40.dp)
                                    .clip(CircleShape),
                                contentScale = ContentScale.Crop
                            )
                        } else {
                            Text(userInitial, color = Black, fontWeight = FontWeight.Bold, fontSize = 16.sp)
                        }
                    }
                    Spacer(modifier = Modifier.width(12.dp))
                    Column {
                        Text("Halo, $userName 👋", fontWeight = FontWeight.Bold, fontSize = 15.sp, color = onSurfaceColor)
                        Text("Mau makan apa hari ini?", fontSize = 12.sp, color = onSurfaceVariant)
                    }
                }
                IconButton(onClick = { toggleDarkMode() }) {
                    Icon(
                        imageVector = if (isDarkMode) Icons.Default.LightMode else Icons.Default.DarkMode,
                        contentDescription = if (isDarkMode) "Light Mode" else "Dark Mode",
                        tint = onSurfaceColor
                    )
                }
            }

            // ── Search Bar ────────────────────────────────────────
            OutlinedTextField(
                value = searchQuery,
                onValueChange = { searchQuery = it },
                placeholder = { Text("Cari makanan...", color = onSurfaceVariant) },
                leadingIcon = { Icon(Icons.Default.Search, contentDescription = null, tint = onSurfaceVariant) },
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp, vertical = 12.dp),
                shape = RoundedCornerShape(12.dp),
                singleLine = true,
                colors = OutlinedTextFieldDefaults.colors(
                    focusedContainerColor = surfaceColor,
                    unfocusedContainerColor = surfaceColor,
                    focusedBorderColor = YellowPrimary,
                    unfocusedBorderColor = MaterialTheme.colorScheme.outline.copy(alpha = 0.4f),
                    focusedTextColor = onSurfaceColor,
                    unfocusedTextColor = onSurfaceColor
                )
            )

            // ── Kategori Filter ───────────────────────────────────
            LazyRow(
                contentPadding = PaddingValues(horizontal = 16.dp),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                modifier = Modifier.padding(bottom = 12.dp)
            ) {
                items(categories.size) { index ->
                    val cat = categories[index]
                    val isSelected = cat == selectedCategory
                    Surface(
                        shape = RoundedCornerShape(20.dp),
                        color = if (isSelected) YellowPrimary else surfaceColor,
                        shadowElevation = if (isSelected) 0.dp else 1.dp,
                        modifier = Modifier.clickable { selectedCategory = cat }
                    ) {
                        Text(
                            text = cat,
                            fontSize = 13.sp,
                            fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Normal,
                            color = if (isSelected) Black else onSurfaceVariant,
                            modifier = Modifier.padding(horizontal = 16.dp, vertical = 8.dp)
                        )
                    }
                }
            }

            // ── Content ───────────────────────────────────────────
            when {
                isLoading -> {
                    Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                        CircularProgressIndicator(color = YellowPrimary)
                    }
                }

                menuList.isEmpty() -> {
                    Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                        Column(horizontalAlignment = Alignment.CenterHorizontally) {
                            Icon(Icons.Default.NoFood, null, modifier = Modifier.size(64.dp), tint = onSurfaceVariant)
                            Spacer(modifier = Modifier.height(12.dp))
                            Text("Belum ada menu 😢", color = onSurfaceVariant, fontSize = 16.sp)
                        }
                    }
                }

                else -> {
                    LazyVerticalGrid(
                        columns = GridCells.Fixed(2),
                        contentPadding = PaddingValues(horizontal = 16.dp, vertical = 8.dp),
                        horizontalArrangement = Arrangement.spacedBy(12.dp),
                        verticalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        if (newestMenu != null && searchQuery.isEmpty() && selectedCategory == "Semua") {
                            item(span = { GridItemSpan(2) }) {
                                NewMenuBannerCard(
                                    item = newestMenu,
                                    onClick = { selectedItem = newestMenu; sheetQuantity = 1 }
                                )
                            }
                        }

                        if (filteredMenu.isEmpty()) {
                            item(span = { GridItemSpan(2) }) {
                                Box(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(top = 40.dp),
                                    contentAlignment = Alignment.Center
                                ) {
                                    Text("Tidak ada menu di kategori ini", color = onSurfaceVariant, fontSize = 14.sp)
                                }
                            }
                        } else {
                            items(filteredMenu) { item ->
                                MenuGridCard(
                                    item = item,
                                    onClick = { navController.navigate("menu_detail/${item.id}") },
                                    onCartClick = { selectedItem = item; sheetQuantity = 1 }
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}

// ── Banner Card NEW MENU ──────────────────────────────────────────────────────
@Composable
fun NewMenuBannerCard(item: MenuItem, onClick: () -> Unit) {
    val surfaceColor = MaterialTheme.colorScheme.surface
    val onSurfaceColor = MaterialTheme.colorScheme.onSurface
    val onSurfaceVariant = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.6f)
    val bgColor = MaterialTheme.colorScheme.background

    Card(
        modifier = Modifier
            .fillMaxWidth()
            .height(160.dp)
            .clickable { onClick() },
        shape = RoundedCornerShape(20.dp),
        colors = CardDefaults.cardColors(containerColor = surfaceColor),
        elevation = CardDefaults.cardElevation(3.dp)
    ) {
        Row(modifier = Modifier.fillMaxSize(), verticalAlignment = Alignment.CenterVertically) {
            Column(
                modifier = Modifier
                    .weight(1f)
                    .padding(start = 20.dp, top = 16.dp, bottom = 16.dp, end = 8.dp),
                verticalArrangement = Arrangement.SpaceBetween
            ) {
                Column {
                    Surface(shape = RoundedCornerShape(6.dp), color = YellowPrimary) {
                        Text(
                            "NEW MENU", fontSize = 10.sp, fontWeight = FontWeight.ExtraBold, color = Black,
                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp)
                        )
                    }
                    Spacer(modifier = Modifier.height(6.dp))
                    Text(item.name, fontSize = 16.sp, fontWeight = FontWeight.ExtraBold, color = onSurfaceColor, maxLines = 2, overflow = TextOverflow.Ellipsis)
                    Text(item.canteenName, fontSize = 11.sp, color = onSurfaceVariant, maxLines = 1, overflow = TextOverflow.Ellipsis)
                }
                Surface(shape = RoundedCornerShape(10.dp), color = YellowPrimary, modifier = Modifier.clickable { onClick() }) {
                    Text(
                        "Order Now", fontSize = 12.sp, fontWeight = FontWeight.Bold, color = Black,
                        modifier = Modifier.padding(horizontal = 14.dp, vertical = 8.dp)
                    )
                }
            }
            Box(
                modifier = Modifier
                    .width(140.dp)
                    .fillMaxHeight()
                    .clip(RoundedCornerShape(topEnd = 20.dp, bottomEnd = 20.dp))
            ) {
                if (item.imageUrl.isNotEmpty()) {
                    Image(
                        painter = rememberAsyncImagePainter(item.imageUrl),
                        contentDescription = item.name,
                        modifier = Modifier.fillMaxSize(),
                        contentScale = ContentScale.Crop
                    )
                } else {
                    Box(modifier = Modifier.fillMaxSize().background(bgColor), contentAlignment = Alignment.Center) {
                        Icon(Icons.Default.Fastfood, null, tint = YellowPrimary, modifier = Modifier.size(48.dp))
                    }
                }
            }
        }
    }
}

// ── Menu Grid Card ────────────────────────────────────────────────────────────
@Composable
fun MenuGridCard(
    item: MenuItem,
    onClick: () -> Unit,
    onCartClick: () -> Unit
) {
    val surfaceColor = MaterialTheme.colorScheme.surface
    val onSurfaceColor = MaterialTheme.colorScheme.onSurface
    val onSurfaceVariant = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.6f)
    val bgColor = MaterialTheme.colorScheme.background

    Card(
        modifier = Modifier
            .fillMaxWidth()
            .clickable { onClick() },
        shape = RoundedCornerShape(16.dp),
        colors = CardDefaults.cardColors(containerColor = surfaceColor),
        elevation = CardDefaults.cardElevation(2.dp)
    ) {
        Column(modifier = Modifier.padding(12.dp)) {
            if (item.imageUrl.isNotEmpty()) {
                Image(
                    painter = rememberAsyncImagePainter(item.imageUrl),
                    contentDescription = item.name,
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(100.dp)
                        .clip(RoundedCornerShape(12.dp)),
                    contentScale = ContentScale.Crop
                )
            } else {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(100.dp)
                        .clip(RoundedCornerShape(12.dp))
                        .background(bgColor),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(Icons.Default.Fastfood, null, tint = YellowPrimary, modifier = Modifier.size(32.dp))
                }
            }
            Spacer(modifier = Modifier.height(8.dp))
            Text(item.name, fontWeight = FontWeight.Bold, fontSize = 13.sp, maxLines = 1, color = onSurfaceColor)
            Text(item.canteenName, fontSize = 11.sp, color = onSurfaceVariant, maxLines = 1)
            Spacer(modifier = Modifier.height(4.dp))
            Text(
                "Rp ${String.format("%,d", item.price).replace(',', '.')}",
                color = YellowPrimary, fontWeight = FontWeight.Bold, fontSize = 13.sp
            )
            Spacer(modifier = Modifier.height(10.dp))
            Button(
                onClick = onCartClick,
                modifier = Modifier
                    .fillMaxWidth()
                    .height(36.dp),
                colors = ButtonDefaults.buttonColors(containerColor = YellowPrimary, contentColor = Black),
                shape = RoundedCornerShape(10.dp),
                contentPadding = PaddingValues(0.dp)
            ) {
                Icon(Icons.Default.ShoppingCart, null, modifier = Modifier.size(14.dp))
                Spacer(modifier = Modifier.width(6.dp))
                Text("Pesan", fontSize = 12.sp, fontWeight = FontWeight.Bold)
            }
        }
    }
}