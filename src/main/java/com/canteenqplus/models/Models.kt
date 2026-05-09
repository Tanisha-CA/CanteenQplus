package com.canteenqplus.models

/**
 * Represents a shop type in the canteen system.
 */
enum class ShopType(val displayName: String, val prefix: String, val avgServiceTimeSeconds: Int) {
    CANTEEN("Canteen", "C", 120),      // 2 min avg
    PRINTSHOP("Print Shop", "P", 90)   // 1.5 min avg
}

/**
 * Represents a token assigned to a user.
 */
data class TokenModel(
    val tokenNumber: Int = 0,
    val shopType: String = ShopType.CANTEEN.name,
    val userId: String = "",
    val userName: String = "",
    val timestamp: Long = System.currentTimeMillis(),
    val status: TokenStatus = TokenStatus.WAITING,
    val extraInfo: String = ""  // e.g. pages for print, pre-order for canteen
) {
    /** Returns formatted token ID like C1, P3 */
    fun formattedToken(): String {
        val shop = ShopType.valueOf(shopType)
        return "${shop.prefix}$tokenNumber"
    }
}

enum class TokenStatus {
    WAITING, SERVING, COMPLETED, CANCELLED
}

/**
 * Represents the state of a shop queue.
 */
data class ShopQueueModel(
    val currentToken: Int = 0,
    val nextToken: Int = 1,
    val isOpen: Boolean = true
) {
    fun tokensAhead(userToken: Int): Int {
        return maxOf(0, userToken - currentToken - 1)
    }

    fun estimatedWaitSeconds(userToken: Int, avgServiceTimeSeconds: Int): Int {
        return tokensAhead(userToken) * avgServiceTimeSeconds
    }
}

/**
 * Represents a user profile stored in Firebase.
 */
data class UserModel(
    val uid: String = "",
    val name: String = "",
    val email: String = "",
    val isAdmin: Boolean = false,
    val fcmToken: String = ""
)

/**
 * Pre-order item for canteen.
 */
data class PreOrderItem(
    val name: String = "",
    val quantity: Int = 0,
    val price: Double = 0.0
)

/**
 * Print job details.
 */
data class PrintJobModel(
    val pages: Int = 1,
    val copies: Int = 1,
    val colorPrint: Boolean = false
) {
    fun totalPages() = pages * copies
    fun estimatedCost() = if (colorPrint) totalPages() * 5.0 else totalPages() * 1.0
}
