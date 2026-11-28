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

data class ShoppingItem(
    val id: String = "",
    val name: String = "",
    val quantity: String = "",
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
