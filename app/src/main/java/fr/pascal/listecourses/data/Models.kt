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

/** Les deux façons de « cocher » un article, plus l'état de départ. */
enum class ItemStatus {
    /** Encore à prendre : visible chez tout le monde dans « À prendre ». */
    TO_BUY,
    /** Mis dans le caddie (icône caddie + flèche). */
    IN_CART,
    /** Reporté : pas trouvé dans ce magasin, à prendre plus tard ailleurs. Reste sur la liste pour la prochaine fois. */
    POSTPONED,
}

data class ShoppingItem(
    val id: String = "",
    val name: String = "",
    /** Quantité exprimée dans [unit] (grammes et millilitres stockés tels quels, pas en kg / L). */
    val quantity: Double = 1.0,
    val unit: QuantityUnit = QuantityUnit.PIECE,
    val addedBy: String = "",
    val createdAt: Timestamp? = null,
    /** À prendre, dans le caddie, ou reporté (absent du magasin, à prendre ailleurs). */
    val status: ItemStatus = ItemStatus.TO_BUY,
    /** Qui a changé le statut en dernier, et quand (« pris par Sophie · 10:42 »). */
    val statusBy: String? = null,
    val statusByName: String? = null,
    val statusAt: Timestamp? = null,
)

data class InviteCode(
    val code: String = "",
    val listId: String = "",
    val createdBy: String = "",
)
