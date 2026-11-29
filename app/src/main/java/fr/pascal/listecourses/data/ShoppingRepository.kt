package fr.pascal.listecourses.data

import kotlinx.coroutines.flow.Flow

/**
 * Contrat d'accès aux données. L'implémentation Firestore arrive à l'étape 2
 * (synchro temps réel via des listeners Firestore exposés en Flow).
 */
interface ShoppingRepository {
    /** Listes auxquelles l'utilisateur courant est abonné, mises à jour en direct. */
    fun observeMyLists(): Flow<List<ShoppingList>>

    /** Articles d'une liste, mis à jour en direct (cochages des autres inclus). */
    fun observeItems(listId: String): Flow<List<ShoppingItem>>

    suspend fun createList(name: String): String
    suspend fun addItem(listId: String, name: String, quantity: Double = 1.0, unit: QuantityUnit = QuantityUnit.PIECE)

    /**
     * Change le statut d'un article au nom de l'utilisateur courant :
     * IN_CART (mis dans le caddie), POSTPONED (reporté) ou TO_BUY (annuler).
     */
    suspend fun setStatus(listId: String, itemId: String, status: ItemStatus)

    /** Après les courses : vide « Dans le caddie » et remet les articles reportés dans « À prendre ». */
    suspend fun finishShopping(listId: String)
    suspend fun deleteItem(listId: String, itemId: String)

    /** Rejoint une liste à partir d'un code d'invitation. Renvoie l'id de la liste. */
    suspend fun joinWithCode(code: String): String
}
