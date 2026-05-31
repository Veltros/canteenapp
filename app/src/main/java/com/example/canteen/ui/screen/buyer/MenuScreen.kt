package com.example.canteen.ui.screen.buyer

import android.widget.Toast
import androidx.compose.material.icons.filled.ArrowBack
import androidx.compose.material.icons.filled.Info
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Restaurant
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.navigation.NavController
import com.example.canteen.data.repository.FirebaseRepository
import com.example.canteen.data.MenuItem
import com.example.canteen.ui.component.MenuCard
import com.example.canteen.ui.theme.*
import kotlinx.coroutines.launch

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun MenuScreen(navController: NavController) {

    // 🌗 Color scheme variables
    val bgColor = MaterialTheme.colorScheme.background
    val surfaceColor = MaterialTheme.colorScheme.surface
    val onSurfaceColor = MaterialTheme.colorScheme.onSurface
    val onSurfaceVariant = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.6f)
    val outlineVariant = MaterialTheme.colorScheme.outline.copy(alpha = 0.4f)

    val context = LocalContext.current
    val repository = remember { FirebaseRepository(context) }
    val scope = rememberCoroutineScope()

    var menuList by remember { mutableStateOf<List<MenuItem>>(emptyList()) }
    var isLoading by remember { mutableStateOf(true) }
    var canteenName by remember { mutableStateOf("Kantin Saya") }

    fun loadData() {
        isLoading = true
        scope.launch {
            val userResult = repository.getCurrentUser()
            userResult.onSuccess { user ->
                val canteenResult = repository.getCanteenByOwnerId(user.id)
                canteenResult.onSuccess { canteen ->
                    if (canteen != null) {
                        canteenName = canteen.name
                        val result = repository.getAllMenu()
                        result.onSuccess { menus ->
                            menuList = menus.filter { it.canteenId == canteen.id }
                        }
                    }
                }
            }
            isLoading = false
        }
    }

    LaunchedEffect(Unit) {
        loadData()
    }

    Scaffold(
        topBar = {
            TopAppBar(
                title = {
                    Column {
                        Text(
                            text = canteenName,
                            fontWeight = FontWeight.Bold,
                            fontSize = 18.sp,
                            color = onSurfaceColor
                        )
                        Text(
                            text = "${menuList.size} menu",
                            fontSize = 12.sp,
                            color = onSurfaceVariant
                        )
                    }
                },
                navigationIcon = {
                    IconButton(onClick = { navController.popBackStack() }) {
                        Icon(
                            Icons.Default.ArrowBack,
                            contentDescription = "Kembali",
                            tint = onSurfaceColor
                        )
                    }
                },
                colors = TopAppBarDefaults.topAppBarColors(
                    containerColor = surfaceColor
                )
            )
        },
        floatingActionButton = {
            FloatingActionButton(
                onClick = { navController.navigate("add_menu") },
                containerColor = YellowPrimary,
                shape = RoundedCornerShape(16.dp)
            ) {
                Icon(Icons.Default.Add, "Tambah Menu", tint = Color.Black)
            }
        },
        containerColor = bgColor
    ) { paddingValues ->

        Box(
            modifier = Modifier
                .fillMaxSize()
                .padding(paddingValues)
        ) {
            if (isLoading) {
                CircularProgressIndicator(
                    modifier = Modifier.align(Alignment.Center),
                    color = YellowPrimary
                )
            } else if (menuList.isEmpty()) {
                Column(
                    modifier = Modifier.align(Alignment.Center),
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    Icon(
                        Icons.Default.Restaurant,
                        null,
                        modifier = Modifier.size(64.dp),
                        tint = outlineVariant
                    )
                    Spacer(modifier = Modifier.height(12.dp))
                    Text(
                        "Belum ada menu 😢",
                        fontSize = 18.sp,
                        fontWeight = FontWeight.Medium,
                        color = onSurfaceVariant
                    )
                    Spacer(modifier = Modifier.height(4.dp))
                    Text(
                        "Tekan tombol + untuk menambah menu",
                        fontSize = 14.sp,
                        color = onSurfaceVariant
                    )
                }
            } else {
                LazyColumn(
                    contentPadding = PaddingValues(16.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    // Info jumlah menu
                    item {
                        Card(
                            modifier = Modifier.fillMaxWidth(),
                            shape = RoundedCornerShape(12.dp),
                            colors = CardDefaults.cardColors(
                                containerColor = YellowPrimary.copy(alpha = 0.1f)
                            )
                        ) {
                            Row(
                                modifier = Modifier.padding(12.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Icon(
                                    Icons.Default.Info,
                                    null,
                                    tint = YellowPrimary,
                                    modifier = Modifier.size(18.dp)
                                )
                                Spacer(modifier = Modifier.width(8.dp))
                                Text(
                                    "${menuList.size} menu ditampilkan",
                                    fontSize = 14.sp,
                                    fontWeight = FontWeight.Medium,
                                    color = onSurfaceColor
                                )
                            }
                        }
                    }

                    items(menuList) { item ->
                        MenuCard(
                            item = item,
                            onEdit = {
                                navController.navigate("edit_menu/${item.id}")
                            },
                            onDelete = {
                                scope.launch {
                                    val result = repository.deleteMenu(item.id)
                                    result.onSuccess {
                                        Toast.makeText(context, "Berhasil dihapus", Toast.LENGTH_SHORT).show()
                                        loadData()
                                    }
                                }
                            }
                        )
                    }
                }
            }
        }
    }
}