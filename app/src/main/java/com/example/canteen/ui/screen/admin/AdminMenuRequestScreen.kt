package com.example.canteen.ui.screen.admin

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
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.navigation.NavController
import androidx.navigation.compose.rememberNavController
import com.example.canteen.data.repository.FirebaseRepository
import com.example.canteen.data.MenuRequest
import com.example.canteen.ui.theme.*
import kotlinx.coroutines.launch
import java.text.NumberFormat
import java.util.*

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun AdminMenuRequestScreen(navController: NavController) {

    // 🌗 Color scheme variables
    val bgColor = MaterialTheme.colorScheme.background
    val surfaceColor = MaterialTheme.colorScheme.surface
    val onSurfaceColor = MaterialTheme.colorScheme.onSurface
    val onSurfaceVariant = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.6f)
    val outlineVariant = MaterialTheme.colorScheme.outline.copy(alpha = 0.2f)

    val context = LocalContext.current
    val repository = remember { FirebaseRepository(context) }
    val scope = rememberCoroutineScope()

    var requests by remember { mutableStateOf<List<MenuRequest>>(emptyList()) }
    var isLoading by remember { mutableStateOf(true) }
    var processingId by remember { mutableStateOf<String?>(null) }
    var snackbarMessage by remember { mutableStateOf<String?>(null) }

    val snackbarHostState = remember { SnackbarHostState() }

    fun loadRequests() {
        scope.launch {
            isLoading = true
            repository.getPendingMenuRequests()
                .onSuccess { requests = it }
                .onFailure { snackbarMessage = "Gagal memuat data: ${it.message}" }
            isLoading = false
        }
    }

    LaunchedEffect(Unit) { loadRequests() }

    LaunchedEffect(snackbarMessage) {
        snackbarMessage?.let {
            snackbarHostState.showSnackbar(it)
            snackbarMessage = null
        }
    }

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text("Menu Request", fontWeight = FontWeight.Bold, color = onSurfaceColor) },
                navigationIcon = {
                    IconButton(onClick = { navController.popBackStack() }) {
                        Icon(Icons.Default.ArrowBack, "Kembali", tint = onSurfaceColor)
                    }
                },
                colors = TopAppBarDefaults.topAppBarColors(containerColor = surfaceColor)
            )
        },
        bottomBar = {
            AdminBottomNavBar(
                navController = navController,
                currentRoute = "admin_menu_requests"
            )
        },
        snackbarHost = { SnackbarHost(snackbarHostState) },
        containerColor = bgColor
    ) { padding ->

        when {
            isLoading -> {
                Box(modifier = Modifier.fillMaxSize().padding(padding), contentAlignment = Alignment.Center) {
                    CircularProgressIndicator(color = YellowPrimary)
                }
            }

            requests.isEmpty() -> {
                Box(modifier = Modifier.fillMaxSize().padding(padding), contentAlignment = Alignment.Center) {
                    Column(horizontalAlignment = Alignment.CenterHorizontally) {
                        Icon(
                            Icons.Default.CheckCircle, null,
                            modifier = Modifier.size(64.dp), tint = outlineVariant
                        )
                        Spacer(modifier = Modifier.height(12.dp))
                        Text("Tidak ada request pending", color = onSurfaceVariant, fontSize = 16.sp)
                    }
                }
            }

            else -> {
                LazyColumn(
                    modifier = Modifier.fillMaxSize().padding(padding),
                    contentPadding = PaddingValues(16.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    items(requests, key = { it.id }) { request ->
                        MenuRequestCard(
                            request = request,
                            isProcessing = processingId == request.id,
                            onApprove = {
                                scope.launch {
                                    processingId = request.id
                                    repository.resolveMenuRequest(request, approved = true)
                                        .onSuccess {
                                            snackbarMessage = "✅ Request disetujui"
                                            loadRequests()
                                        }
                                        .onFailure { snackbarMessage = "❌ Gagal: ${it.message}" }
                                    processingId = null
                                }
                            },
                            onReject = {
                                scope.launch {
                                    processingId = request.id
                                    repository.resolveMenuRequest(request, approved = false)
                                        .onSuccess {
                                            snackbarMessage = "🚫 Request ditolak"
                                            loadRequests()
                                        }
                                        .onFailure { snackbarMessage = "❌ Gagal: ${it.message}" }
                                    processingId = null
                                }
                            }
                        )
                    }
                }
            }
        }
    }
}

@Composable
fun MenuRequestCard(
    request: MenuRequest,
    isProcessing: Boolean,
    onApprove: () -> Unit,
    onReject: () -> Unit
) {
    val surfaceColor = MaterialTheme.colorScheme.surface
    val onSurfaceColor = MaterialTheme.colorScheme.onSurface
    val onSurfaceVariant = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.6f)
    val outlineVariant = MaterialTheme.colorScheme.outline.copy(alpha = 0.2f)

    val typeLabel = when (request.type) {
        "add" -> "➕ Tambah Menu"
        "edit" -> "✏️ Edit Menu"
        "delete" -> "🗑️ Hapus Menu"
        else -> request.type
    }
    val typeColor = when (request.type) {
        "add" -> Color(0xFF4CAF50)
        "edit" -> Color(0xFF2196F3)
        "delete" -> RedError
        else -> onSurfaceVariant
    }

    Card(
        shape = RoundedCornerShape(16.dp),
        colors = CardDefaults.cardColors(containerColor = surfaceColor),
        elevation = CardDefaults.cardElevation(2.dp),
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(modifier = Modifier.padding(16.dp)) {

            // Header: type + canteen
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Card(
                    shape = RoundedCornerShape(8.dp),
                    colors = CardDefaults.cardColors(containerColor = typeColor.copy(alpha = 0.1f))
                ) {
                    Text(
                        typeLabel,
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp),
                        fontSize = 11.sp,
                        fontWeight = FontWeight.Bold,
                        color = typeColor
                    )
                }
                Text(request.canteenName, fontSize = 11.sp, color = onSurfaceVariant)
            }

            Spacer(modifier = Modifier.height(12.dp))

            // Nama menu
            Text(request.name, fontWeight = FontWeight.Bold, fontSize = 16.sp, color = onSurfaceColor)
            Spacer(modifier = Modifier.height(4.dp))

            // Harga + Kategori
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                if (request.type != "delete") {
                    Text(
                        "Rp ${NumberFormat.getNumberInstance(Locale("id")).format(request.price)}",
                        fontSize = 14.sp,
                        color = YellowPrimary,
                        fontWeight = FontWeight.SemiBold
                    )
                    Text(request.category, fontSize = 12.sp, color = onSurfaceVariant)
                }
            }

            Spacer(modifier = Modifier.height(4.dp))
            Text("Dari: ${request.sellerName}", fontSize = 12.sp, color = onSurfaceVariant)

            Spacer(modifier = Modifier.height(16.dp))
            HorizontalDivider(color = outlineVariant)
            Spacer(modifier = Modifier.height(12.dp))

            // Action buttons
            if (isProcessing) {
                Box(modifier = Modifier.fillMaxWidth(), contentAlignment = Alignment.Center) {
                    CircularProgressIndicator(
                        modifier = Modifier.size(28.dp),
                        color = YellowPrimary,
                        strokeWidth = 2.dp
                    )
                }
            } else {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    OutlinedButton(
                        onClick = onReject,
                        modifier = Modifier.weight(1f),
                        colors = ButtonDefaults.outlinedButtonColors(contentColor = RedError),
                        border = ButtonDefaults.outlinedButtonBorder.copy(
                            brush = androidx.compose.ui.graphics.SolidColor(RedError)
                        )
                    ) {
                        Icon(Icons.Default.Close, null, modifier = Modifier.size(16.dp))
                        Spacer(modifier = Modifier.width(4.dp))
                        Text("Tolak")
                    }
                    Button(
                        onClick = onApprove,
                        modifier = Modifier.weight(1f),
                        colors = ButtonDefaults.buttonColors(
                            containerColor = YellowPrimary,
                            contentColor = Color.Black
                        )
                    ) {
                        Icon(Icons.Default.Check, null, modifier = Modifier.size(16.dp))
                        Spacer(modifier = Modifier.width(4.dp))
                        Text("Setujui", fontWeight = FontWeight.Bold)
                    }
                }
            }
        }
    }
}

@Preview(showBackground = true, showSystemUi = true)
@Composable
fun AdminMenuRequestScreenPreview() {
    AdminMenuRequestScreen(navController = rememberNavController())
}