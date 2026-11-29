package fr.pascal.listecourses.data

import com.google.firebase.Timestamp

/**
 * Modèle de données Firestore (voir README, section « Modèle de données »).
 *
 * users/{uid}                      -> AppUser
 * lists/{listId}                   -> ShoppingList
 * lists/{listId}/items/{itemId}    -> ShoppingItem
 * inviteCodes/{code}               -> InviteCode
 */

data class AppUser(
    val uid: String = "",
    val displayName: String = "",
)

data class ShoppingList(
    val id: String = "",
    val name: String = "",
    val ownerId: String = "",
    /** UID des personnes abonnées à la liste (propriétaire inclus). */
    val memberIds: List<String> = emptyList(),
    /** Prénoms des abonnés, indexés par UID, pour afficher « pris par … ». */
    val memberNames: Map<String, String> = emptyMap(),
    val inviteCode: String = "",
    val createdAt: Timestamp? = null,
)

/** Unité de quantité d'un article : à la pièce (3 bouteilles), en grammes ou en millilitres. */
enum class QuantityUnit(val symbol: String) {
    PIECE("pièces"),
    GRAM("g"),
    MILLILITER("ml");

    /** Libellé lisible : « × 3 », « 750 g », « 1,5 kg », « 1 L ». */
    fun format(quantity: Double): String {
        fun n(v: Double) = if (v % 1.0 == 0.0) v.toLong().toString() else v.toString().replace('.', ',')
        return when (this) {
            PIECE -> "× ${n(quantity)}"
            GRAM -> if (quantity >= 1000) "${n(quantity / 1000)} kg" else "${n(quantity)} g"
            MILLILITER -> if (quantity >= 1000) "${n(quantity / 1000)} L" else "${n(quantity)} ml"
        }
    }
}

data class ShoppingItem(
    val id: String = "",
    val name: String = "",
    /** Quantité exprimée dans [unit] (grammes et millilitres stockés tels quels, pas en kg / L). */
    val quantity: Double = 1.0,
    val unit: QuantityUnit = QuantityUnit.PIECE,
    val addedBy: String = "",
    val createdAt: Timestamp? = null,
    /** Coché = mis dans le caddie par quelqu'un : disparaît de la liste « à prendre » de tous. */
    val checked: Boolean = false,
    val checkedBy: String? = null,
    val checkedByName: String? = null,
    val checkedAt: Timestamp? = null,
)

data class InviteCode(
    val code: String = "",
    val listId: String = "",
    val createdBy: String = "",
)
