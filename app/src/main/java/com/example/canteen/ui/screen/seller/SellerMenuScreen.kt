package com.example.canteen.ui.screen.seller

import android.content.Context
import android.net.Uri
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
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
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.navigation.NavController
import androidx.navigation.compose.rememberNavController
import coil.compose.rememberAsyncImagePainter
import com.example.canteen.data.repository.FirebaseRepository
import com.example.canteen.data.MenuItem
import com.example.canteen.ui.theme.*
import kotlinx.coroutines.launch

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun SellerMenuScreen(navController: NavController) {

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

    var menuList by remember { mutableStateOf<List<MenuItem>>(emptyList()) }
    var isLoading by remember { mutableStateOf(true) }
    var canteenId by remember { mutableStateOf("") }
    var canteenName by remember { mutableStateOf("") }
    var sellerId by remember { mutableStateOf("") }
    var sellerName by remember { mutableStateOf("") }

    var showAddSheet by remember { mutableStateOf(false) }
    var showEditSheet by remember { mutableStateOf(false) }
    var showDeleteDialog by remember { mutableStateOf(false) }
    var selectedMenu by remember { mutableStateOf<MenuItem?>(null) }

    val snackbarHostState = remember { SnackbarHostState() }
    var snackMsg by remember { mutableStateOf<String?>(null) }

    fun loadMenu() {
        scope.launch {
            isLoading = true
            if (canteenId.isNotEmpty()) {
                repository.getMenuByCanteen(canteenId)
                    .onSuccess { menuList = it }
                    .onFailure { snackMsg = "Gagal memuat menu: ${it.message}" }
            }
            isLoading = false
        }
    }

    LaunchedEffect(canteenId) { if (canteenId.isNotEmpty()) loadMenu() }

    LaunchedEffect(Unit) {
        repository.getCurrentUser().onSuccess { user ->
            sellerId = user.id
            sellerName = user.name
            repository.getCanteenByOwnerId(user.id).onSuccess { canteen ->
                if (canteen != null) {
                    canteenId = canteen.id
                    canteenName = canteen.name
                }
            }
        }
    }

    LaunchedEffect(snackMsg) {
        snackMsg?.let { snackbarHostState.showSnackbar(it); snackMsg = null }
    }

    if (showAddSheet) {
        MenuFormSheet(
            title = "Tambah Menu",
            repository = repository,
            onDismiss = { showAddSheet = false },
            onSubmit = { name, price, imageUrl, category ->
                scope.launch {
                    repository.submitMenuRequest(
                        sellerId = sellerId, sellerName = sellerName,
                        canteenId = canteenId, canteenName = canteenName,
                        name = name, price = price, imageUrl = imageUrl, category = category
                    ).onSuccess {
                        snackMsg = "✅ Request tambah menu dikirim, menunggu persetujuan admin"
                        showAddSheet = false
                    }.onFailure { snackMsg = "❌ Gagal: ${it.message}" }
                }
            }
        )
    }

    if (showEditSheet && selectedMenu != null) {
        MenuFormSheet(
            title = "Edit Menu",
            repository = repository,
            initialName = selectedMenu!!.name,
            initialPrice = selectedMenu!!.price.toString(),
            initialImageUrl = selectedMenu!!.imageUrl,
            initialCategory = selectedMenu!!.category,
            onDismiss = { showEditSheet = false },
            onSubmit = { name, price, imageUrl, category ->
                scope.launch {
                    repository.submitMenuEditRequest(
                        sellerId = sellerId, sellerName = sellerName,
                        canteenId = canteenId, canteenName = canteenName,
                        menuId = selectedMenu!!.id, name = name,
                        price = price, imageUrl = imageUrl, category = category
                    ).onSuccess {
                        snackMsg = "✅ Request edit menu dikirim, menunggu persetujuan admin"
                        showEditSheet = false
                    }.onFailure { snackMsg = "❌ Gagal: ${it.message}" }
                }
            }
        )
    }

    if (showDeleteDialog && selectedMenu != null) {
        AlertDialog(
            onDismissRequest = { showDeleteDialog = false },
            icon = { Icon(Icons.Default.Delete, null, tint = RedError) },
            title = { Text("Hapus Menu?") },
            text = { Text("Request hapus \"${selectedMenu!!.name}\" akan dikirim ke admin untuk disetujui.") },
            confirmButton = {
                Button(
                    onClick = {
                        scope.launch {
                            repository.submitMenuDeleteRequest(
                                sellerId = sellerId, sellerName = sellerName,
                                canteenId = canteenId, canteenName = canteenName,
                                menuId = selectedMenu!!.id, menuName = selectedMenu!!.name
                            ).onSuccess {
                                snackMsg = "✅ Request hapus menu dikirim, menunggu persetujuan admin"
                                showDeleteDialog = false
                            }.onFailure { snackMsg = "❌ Gagal: ${it.message}" }
                        }
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = RedError)
                ) { Text("Kirim Request") }
            },
            dismissButton = {
                TextButton(onClick = { showDeleteDialog = false }) { Text("Batal") }
            }
        )
    }

    Scaffold(
        topBar = {
            TopAppBar(
                title = {
                    Column {
                        Text("Kelola Menu", fontWeight = FontWeight.Bold, fontSize = 16.sp, color = onSurfaceColor)
                        if (canteenName.isNotEmpty()) Text(canteenName, fontSize = 12.sp, color = onSurfaceVariant)
                    }
                },
                navigationIcon = {
                    IconButton(onClick = { navController.popBackStack() }) {
                        Icon(Icons.Default.ArrowBack, null, tint = onSurfaceColor)
                    }
                },
                actions = {
                    IconButton(onClick = { showAddSheet = true }) {
                        Icon(Icons.Default.Add, null, tint = onSurfaceColor)
                    }
                },
                colors = TopAppBarDefaults.topAppBarColors(
                    containerColor = surfaceColor,
                    titleContentColor = onSurfaceColor
                )
            )
        },
        floatingActionButton = {
            FloatingActionButton(
                onClick = { showAddSheet = true },
                containerColor = YellowPrimary,
                contentColor = Color.Black
            ) {
                Icon(Icons.Default.Add, contentDescription = "Tambah Menu")
            }
        },
        snackbarHost = { SnackbarHost(snackbarHostState) },
        containerColor = bgColor
    ) { padding ->
        when {
            isLoading -> Box(Modifier.fillMaxSize().padding(padding), Alignment.Center) {
                CircularProgressIndicator(color = YellowPrimary)
            }
            canteenId.isEmpty() -> Box(Modifier.fillMaxSize().padding(padding), Alignment.Center) {
                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    Icon(Icons.Default.Store, null, modifier = Modifier.size(64.dp), tint = outlineVariant)
                    Spacer(Modifier.height(12.dp))
                    Text("Kamu belum punya kantin", color = onSurfaceVariant, fontSize = 16.sp)
                    Text("Hubungi admin untuk setup kantin", fontSize = 13.sp, color = onSurfaceVariant)
                }
            }
            menuList.isEmpty() -> Box(Modifier.fillMaxSize().padding(padding), Alignment.Center) {
                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    Icon(Icons.Default.MenuBook, null, modifier = Modifier.size(64.dp), tint = outlineVariant)
                    Spacer(Modifier.height(12.dp))
                    Text("Belum ada menu", color = onSurfaceVariant, fontSize = 16.sp)
                    Spacer(Modifier.height(8.dp))
                    Button(
                        onClick = { showAddSheet = true },
                        colors = ButtonDefaults.buttonColors(
                            containerColor = YellowPrimary,
                            contentColor = Color.Black
                        )
                    ) {
                        Icon(Icons.Default.Add, null, modifier = Modifier.size(16.dp))
                        Spacer(Modifier.width(6.dp))
                        Text("Tambah Menu Pertama", fontWeight = FontWeight.Bold)
                    }
                }
            }
            else -> LazyColumn(
                modifier = Modifier.fillMaxSize().padding(padding),
                contentPadding = PaddingValues(16.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                item {
                    Card(
                        shape = RoundedCornerShape(10.dp),
                        colors = CardDefaults.cardColors(
                            containerColor = YellowPrimary.copy(alpha = 0.15f)
                        )
                    ) {
                        Row(
                            modifier = Modifier.padding(12.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Icon(Icons.Default.Info, null, tint = YellowPrimary, modifier = Modifier.size(16.dp))
                            Spacer(Modifier.width(8.dp))
                            Text(
                                "Perubahan menu memerlukan persetujuan admin",
                                fontSize = 12.sp,
                                color = onSurfaceColor
                            )
                        }
                    }
                }
                items(menuList, key = { it.id }) { menu ->
                    SellerMenuItemCard(
                        menu = menu,
                        onEdit = { selectedMenu = menu; showEditSheet = true },
                        onDelete = { selectedMenu = menu; showDeleteDialog = true }
                    )
                }
            }
        }
    }
}

@Composable
fun SellerMenuItemCard(menu: MenuItem, onEdit: () -> Unit, onDelete: () -> Unit) {
    val surfaceColor = MaterialTheme.colorScheme.surface
    val onSurfaceColor = MaterialTheme.colorScheme.onSurface
    val onSurfaceVariant = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.6f)
    val bgColor = MaterialTheme.colorScheme.background

    Card(
        shape = RoundedCornerShape(14.dp),
        colors = CardDefaults.cardColors(containerColor = surfaceColor),
        elevation = CardDefaults.cardElevation(2.dp),
        modifier = Modifier.fillMaxWidth()
    ) {
        Row(
            modifier = Modifier.fillMaxWidth().padding(14.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            if (menu.imageUrl.isNotEmpty()) {
                Image(
                    painter = rememberAsyncImagePainter(menu.imageUrl),
                    contentDescription = menu.name,
                    modifier = Modifier.size(56.dp).clip(RoundedCornerShape(10.dp)),
                    contentScale = ContentScale.Crop
                )
            } else {
                Box(
                    modifier = Modifier.size(56.dp).background(bgColor, RoundedCornerShape(10.dp)),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(Icons.Default.Fastfood, null, tint = YellowPrimary, modifier = Modifier.size(28.dp))
                }
            }
            Spacer(Modifier.width(12.dp))
            Column(modifier = Modifier.weight(1f)) {
                Text(menu.name, fontWeight = FontWeight.Bold, fontSize = 14.sp, color = onSurfaceColor)
                Spacer(Modifier.height(2.dp))
                Text(
                    "Rp ${String.format("%,d", menu.price).replace(',', '.')}",
                    fontSize = 13.sp,
                    color = YellowPrimary,
                    fontWeight = FontWeight.SemiBold
                )
                if (menu.category.isNotEmpty()) {
                    Spacer(Modifier.height(2.dp))
                    Text(menu.category, fontSize = 11.sp, color = onSurfaceVariant)
                }
            }
            Row {
                IconButton(onClick = onEdit) {
                    Icon(Icons.Default.Edit, null, tint = Color(0xFF2196F3), modifier = Modifier.size(20.dp))
                }
                IconButton(onClick = onDelete) {
                    Icon(Icons.Default.Delete, null, tint = RedError, modifier = Modifier.size(20.dp))
                }
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun MenuFormSheet(
    title: String,
    repository: FirebaseRepository,
    initialName: String = "",
    initialPrice: String = "",
    initialImageUrl: String = "",
    initialCategory: String = "",
    onDismiss: () -> Unit,
    onSubmit: (name: String, price: Int, imageUrl: String, category: String) -> Unit
) {
    // 🌗 Color scheme variables
    val bgColor = MaterialTheme.colorScheme.background
    val surfaceColor = MaterialTheme.colorScheme.surface
    val onSurfaceColor = MaterialTheme.colorScheme.onSurface
    val onSurfaceVariant = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.6f)
    val outlineVariant = MaterialTheme.colorScheme.outline.copy(alpha = 0.4f)

    val categories = listOf("Makanan", "Minuman", "Snack", "Dessert", "Lainnya")
    val scope = rememberCoroutineScope()

    var name by remember { mutableStateOf(initialName) }
    var price by remember { mutableStateOf(initialPrice) }
    var category by remember { mutableStateOf(initialCategory.ifEmpty { categories[0] }) }
    var categoryExpanded by remember { mutableStateOf(false) }
    var nameError by remember { mutableStateOf(false) }
    var priceError by remember { mutableStateOf(false) }

    var imageUri by remember { mutableStateOf<Uri?>(null) }
    var imageUrl by remember { mutableStateOf(initialImageUrl) }
    var isUploading by remember { mutableStateOf(false) }
    var uploadError by remember { mutableStateOf<String?>(null) }

    val launcher = rememberLauncherForActivityResult(ActivityResultContracts.GetContent()) { uri ->
        if (uri != null) { imageUri = uri; imageUrl = ""; uploadError = null }
    }

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        containerColor = surfaceColor
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 20.dp)
                .padding(bottom = 32.dp)
        ) {
            Text(title, fontWeight = FontWeight.Bold, fontSize = 18.sp, color = onSurfaceColor)
            Spacer(Modifier.height(20.dp))

            OutlinedTextField(
                value = name, onValueChange = { name = it; nameError = false },
                label = { Text("Nama Menu") }, isError = nameError,
                supportingText = { if (nameError) Text("Nama tidak boleh kosong") },
                modifier = Modifier.fillMaxWidth(), shape = RoundedCornerShape(10.dp),
                colors = OutlinedTextFieldDefaults.colors(
                    focusedBorderColor = YellowPrimary,
                    focusedLabelColor = YellowPrimary,
                    unfocusedBorderColor = outlineVariant,
                    focusedTextColor = onSurfaceColor,
                    unfocusedTextColor = onSurfaceColor
                )
            )
            Spacer(Modifier.height(12.dp))

            OutlinedTextField(
                value = price, onValueChange = { price = it.filter { c -> c.isDigit() }; priceError = false },
                label = { Text("Harga (Rp)") }, isError = priceError,
                supportingText = { if (priceError) Text("Harga tidak valid") },
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                modifier = Modifier.fillMaxWidth(), shape = RoundedCornerShape(10.dp),
                colors = OutlinedTextFieldDefaults.colors(
                    focusedBorderColor = YellowPrimary,
                    focusedLabelColor = YellowPrimary,
                    unfocusedBorderColor = outlineVariant,
                    focusedTextColor = onSurfaceColor,
                    unfocusedTextColor = onSurfaceColor
                )
            )
            Spacer(Modifier.height(12.dp))

            ExposedDropdownMenuBox(expanded = categoryExpanded, onExpandedChange = { categoryExpanded = it }) {
                OutlinedTextField(
                    value = category, onValueChange = {}, readOnly = true,
                    label = { Text("Kategori") },
                    trailingIcon = { ExposedDropdownMenuDefaults.TrailingIcon(expanded = categoryExpanded) },
                    modifier = Modifier.fillMaxWidth().menuAnchor(), shape = RoundedCornerShape(10.dp),
                    colors = OutlinedTextFieldDefaults.colors(
                        focusedBorderColor = YellowPrimary,
                        focusedLabelColor = YellowPrimary,
                        unfocusedBorderColor = outlineVariant,
                        focusedTextColor = onSurfaceColor,
                        unfocusedTextColor = onSurfaceColor
                    )
                )
                ExposedDropdownMenu(
                    expanded = categoryExpanded,
                    onDismissRequest = { categoryExpanded = false },
                    containerColor = surfaceColor
                ) {
                    categories.forEach { cat ->
                        DropdownMenuItem(
                            text = { Text(cat, color = onSurfaceColor) },
                            onClick = { category = cat; categoryExpanded = false }
                        )
                    }
                }
            }
            Spacer(Modifier.height(12.dp))

            // ── Area pilih foto ───────────────────────────────
            Text("Foto Menu", fontSize = 14.sp, fontWeight = FontWeight.Medium, color = onSurfaceVariant)
            Spacer(Modifier.height(6.dp))

            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(160.dp)
                    .clip(RoundedCornerShape(12.dp))
                    .border(1.dp, outlineVariant, RoundedCornerShape(12.dp))
                    .background(bgColor)
                    .clickable { launcher.launch("image/*") },
                contentAlignment = Alignment.Center
            ) {
                when {
                    imageUri != null -> {
                        Image(
                            painter = rememberAsyncImagePainter(imageUri),
                            contentDescription = "Preview",
                            modifier = Modifier.fillMaxSize(),
                            contentScale = ContentScale.Crop
                        )
                        Box(
                            Modifier.fillMaxSize().background(Color.Black.copy(alpha = 0.3f)),
                            Alignment.Center
                        ) {
                            Icon(
                                Icons.Default.Edit, "Ganti gambar",
                                tint = Color.White, modifier = Modifier.size(32.dp)
                            )
                        }
                    }
                    imageUrl.isNotEmpty() -> {
                        Image(
                            painter = rememberAsyncImagePainter(imageUrl),
                            contentDescription = "Preview",
                            modifier = Modifier.fillMaxSize(),
                            contentScale = ContentScale.Crop
                        )
                        Box(
                            Modifier.fillMaxSize().background(Color.Black.copy(alpha = 0.3f)),
                            Alignment.Center
                        ) {
                            Icon(
                                Icons.Default.Edit, "Ganti gambar",
                                tint = Color.White, modifier = Modifier.size(32.dp)
                            )
                        }
                    }
                    else -> {
                        Column(horizontalAlignment = Alignment.CenterHorizontally) {
                            Icon(
                                Icons.Default.AddPhotoAlternate, null,
                                modifier = Modifier.size(40.dp), tint = onSurfaceVariant
                            )
                            Spacer(Modifier.height(8.dp))
                            Text("Ketuk untuk pilih foto", fontSize = 13.sp, color = onSurfaceVariant)
                        }
                    }
                }
            }

            if (uploadError != null) {
                Spacer(Modifier.height(4.dp))
                Text(uploadError!!, color = RedError, fontSize = 12.sp)
            }

            Spacer(Modifier.height(24.dp))

            Button(
                onClick = {
                    nameError = name.isBlank()
                    priceError = price.isBlank() || price.toIntOrNull() == null
                    if (nameError || priceError) return@Button

                    scope.launch {
                        val finalImageUrl = if (imageUri != null) {
                            isUploading = true
                            val result = repository.uploadMenuImage(imageUri!!)
                            isUploading = false
                            result.getOrElse {
                                uploadError = "Upload gambar gagal: ${it.message}"
                                return@launch
                            }
                        } else {
                            imageUrl
                        }
                        onSubmit(name.trim(), price.toInt(), finalImageUrl, category)
                    }
                },
                modifier = Modifier.fillMaxWidth(),
                colors = ButtonDefaults.buttonColors(
                    containerColor = YellowPrimary,
                    contentColor = Color.Black
                ),
                shape = RoundedCornerShape(10.dp),
                enabled = !isUploading
            ) {
                if (isUploading) {
                    CircularProgressIndicator(
                        modifier = Modifier.size(20.dp),
                        color = Color.Black,
                        strokeWidth = 2.dp
                    )
                    Spacer(Modifier.width(8.dp))
                    Text("Mengupload foto...", fontWeight = FontWeight.Bold)
                } else {
                    Text("Kirim Request", fontWeight = FontWeight.Bold, modifier = Modifier.padding(vertical = 4.dp))
                }
            }

            Spacer(Modifier.height(8.dp))
            TextButton(onClick = onDismiss, modifier = Modifier.fillMaxWidth()) {
                Text("Batal", color = onSurfaceVariant)
            }
        }
    }
}

@Preview(showBackground = true, showSystemUi = true, name = "Seller Menu Screen")
@Composable
fun SellerMenuScreenPreview() {
    SellerMenuScreen(navController = rememberNavController())
}