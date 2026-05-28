package com.example.canteen.data

data class MenuRequest(
    val id: String = "",
    val sellerId: String = "",
    val sellerName: String = "",
    val canteenId: String = "",
    val canteenName: String = "",
    val menuId: String = "",
    val name: String = "",
    val price: Int = 0,
    val imageUrl: String = "",
    val category: String = "",
    val status: String = "pending", // pending | approved | rejected
    val type: String = "add",       // add | edit | delete
    val createdAt: Long = System.currentTimeMillis()
)