    package com.example.canteen.data.repository

    import android.content.Context
    import kotlinx.coroutines.tasks.await
    import android.net.Uri
    import com.google.firebase.auth.FirebaseAuth
    import com.google.firebase.firestore.FirebaseFirestore
    import com.example.canteen.data.MenuRequest
    import com.example.canteen.data.MenuItem
    import com.example.canteen.data.CartItem

    class FirebaseRepository(context: Context) {

        private val auth = FirebaseAuth.getInstance()
        private val firestore = FirebaseFirestore.getInstance()

        private val authRepo = AuthRepository(auth, firestore)
        private val menuRepo = MenuRepository(firestore)
        private val menuRequestRepo = MenuRequestRepository(firestore)
        private val canteenRepo = CanteenRepository(firestore)
        private val cartRepo = CartRepository(firestore)
        private val orderRepo = OrderRepository(firestore)
        private val sellerRepo = SellerRepository(firestore)
        private val cloudinaryRepo = CloudinaryRepository(context)


        suspend fun register(email: String, password: String, name: String, role: String = "buyer") =
            authRepo.register(email, password, name, role)

        suspend fun login(email: String, password: String) =
            authRepo.login(email, password)

        fun logout() =
            authRepo.logout()

        fun getCurrentUserId(): String? =
            authRepo.getCurrentUserId()

        fun isUserLoggedIn(): Boolean =
            authRepo.isUserLoggedIn()

        suspend fun getUserById(userId: String) =
            authRepo.getUserById(userId)

        suspend fun getCurrentUser() =
            authRepo.getCurrentUser()

        suspend fun updateUserRole(userId: String, role: String) =
            authRepo.updateUserRole(userId, role)

        // =============================
        // 🍔 MENU OPERATIONS
        // =============================

        suspend fun getAllMenu() =
            menuRepo.getAllMenu()

        suspend fun getMenuByCanteen(canteenId: String) =
            menuRepo.getMenuByCanteen(canteenId)

        suspend fun getMenuById(menuId: String) =
            menuRepo.getMenuById(menuId)

        suspend fun addMenu(canteenId: String, canteenName: String, name: String, price: Int, imageUrl: String, category: String) =
            menuRepo.addMenu(canteenId, canteenName, name, price, imageUrl, category)

        suspend fun updateMenu(menuId: String, name: String, price: Int, imageUrl: String, category: String) =
            menuRepo.updateMenu(menuId, name, price, imageUrl, category)

        suspend fun deleteMenu(menuId: String) =
            menuRepo.deleteMenu(menuId)

        // =============================
        // 📋 MENU REQUESTS
        // =============================

        suspend fun submitMenuRequest(
            sellerId: String, sellerName: String, canteenId: String, canteenName: String,
            name: String, price: Int, imageUrl: String, category: String
        ) = menuRequestRepo.submitMenuRequest(sellerId, sellerName, canteenId, canteenName, name, price, imageUrl, category)

        suspend fun submitMenuEditRequest(
            sellerId: String, sellerName: String, canteenId: String, canteenName: String,
            menuId: String, name: String, price: Int, imageUrl: String, category: String
        ) = menuRequestRepo.submitMenuEditRequest(sellerId, sellerName, canteenId, canteenName, menuId, name, price, imageUrl, category)

        suspend fun submitMenuDeleteRequest(
            sellerId: String, sellerName: String, canteenId: String, canteenName: String,
            menuId: String, menuName: String
        ) = menuRequestRepo.submitMenuDeleteRequest(sellerId, sellerName, canteenId, canteenName, menuId, menuName)

        suspend fun getPendingMenuRequests() =
            menuRequestRepo.getPendingMenuRequests()

        suspend fun getMenuRequestsBySeller(sellerId: String) =
            menuRequestRepo.getMenuRequestsBySeller(sellerId)

        suspend fun resolveMenuRequest(request: MenuRequest, approved: Boolean) =
            menuRequestRepo.resolveMenuRequest(request, approved)

        // =============================
        // 🏪 CANTEEN OPERATIONS
        // =============================

        suspend fun getCanteenByOwnerId(ownerId: String) =
            canteenRepo.getCanteenByOwnerId(ownerId)

        suspend fun getAllCanteens() =
            canteenRepo.getAllCanteens()

        suspend fun createCanteen(name: String, ownerId: String, ownerName: String) =
            canteenRepo.createCanteen(name, ownerId, ownerName)

        // =============================
        // 🛒 CART OPERATIONS
        // =============================

        suspend fun addToCart(userId: String, menuItem: MenuItem, quantity: Int = 1) =
            cartRepo.addToCart(userId, menuItem, quantity)

        suspend fun getCartItems(userId: String) =
            cartRepo.getCartItems(userId)

        suspend fun updateCartQuantity(userId: String, itemId: String, quantity: Int) =
            cartRepo.updateCartQuantity(userId, itemId, quantity)

        suspend fun removeFromCart(userId: String, itemId: String) =
            cartRepo.removeFromCart(userId, itemId)

        suspend fun clearCart(userId: String) =
            cartRepo.clearCart(userId)

        suspend fun getCartCount(userId: String) =
            cartRepo.getCartCount(userId)

        // =============================
        // 📝 ORDER OPERATIONS
        // =============================

        suspend fun createOrder(userId: String, userName: String, items: List<CartItem>, totalPrice: Int) =
            orderRepo.createOrder(userId, userName, items, totalPrice)

        suspend fun getOrdersByUser(userId: String) =
            orderRepo.getOrdersByUser(userId)

        suspend fun getOrdersForSeller(canteenId: String) =
            orderRepo.getOrdersForSeller(canteenId)

        suspend fun getCompletedOrdersForSeller(canteenId: String) =
            orderRepo.getCompletedOrdersForSeller(canteenId)

        suspend fun updateOrderStatus(orderId: String, status: String) =
            orderRepo.updateOrderStatus(orderId, status)

        // =============================
        // 📝 SELLER REQUESTS
        // =============================

        suspend fun submitSellerRequest(userId: String, userName: String, canteenName: String, description: String) =
            sellerRepo.submitSellerRequest(userId, userName, canteenName, description)

        suspend fun getPendingSellerRequests() =
            sellerRepo.getPendingSellerRequests()

        suspend fun updateSellerRequestStatus(requestId: String, status: String) =
            sellerRepo.updateSellerRequestStatus(requestId, status)

        // =============================
        // 🖼️ IMAGE UPLOAD (Cloudinary)
        // =============================

        suspend fun uploadMenuImage(imageUri: Uri) =
            cloudinaryRepo.uploadImage(imageUri)

        suspend fun uploadProfileImage(imageUri: Uri) =
            cloudinaryRepo.uploadImage(imageUri)

        suspend fun updateUserProfileImage(userId: String, imageUrl: String): Result<Unit> {
            return try {
                firestore.collection("users")
                    .document(userId)
                    .update("profileImage", imageUrl)
                    .await()
                Result.success(Unit)
            } catch (e: Exception) {
                Result.failure(e)
            }
        }

        suspend fun updateUserName(userId: String, newName: String) =
            authRepo.updateUserName(userId, newName)
    }