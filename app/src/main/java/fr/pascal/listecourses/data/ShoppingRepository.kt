package fr.pascal.listecourses.data

import kotlinx.coroutines.flow.Flow

/**
 * Contrat d'accès aux données. L'implémentation arrive à l'étape 2 :
 * documents Automerge stockés sur le téléphone, chaque modification étant
 * envoyée aussitôt aux autres participants (Nearby Connections en magasin, WebRTC à distance).
 */
interface ShoppingRepository {
    /** Listes auxquelles ce téléphone participe, mises à jour à chaque fusion. */
    fun observeMyLists(): Flow<List<ShoppingList>>

    /** Une liste, mise à jour en direct (mouvements et messages des autres inclus). */
    fun observeList(listId: String): Flow<ShoppingList>

    /** État de la synchro : téléphones à proximité, dernier échange. */
    fun observeSyncState(listId: String): Flow<SyncState>

    /** Nouvelle liste vide. */
    suspend fun createList(name: String): String
    suspend fun renameList(listId: String, name: String)

    /**
     * Crée une nouvelle liste à partir d'une ancienne, articles remis « à prendre » :
     * tous ([onlyMissing] = false) ou seulement ceux qui avaient été reportés ([onlyMissing] = true).
     * Avec [keepMembers], les mêmes participants la reçoivent sans nouvelle invitation.
     */
    suspend fun createFromList(sourceListId: String, name: String, onlyMissing: Boolean, keepMembers: Boolean): String

    suspend fun addItem(listId: String, name: String, quantity: Double = 1.0, unit: QuantityUnit = QuantityUnit.PIECE)
    suspend fun updateItem(listId: String, itemId: String, quantity: Double? = null, unit: QuantityUnit? = null, brand: String? = null)

    /**
     * Change le statut d'un article au nom de l'utilisateur courant :
     * IN_CART (mis dans le caddie), POSTPONED (reporté) ou TO_BUY (annuler).
     */
    suspend fun setStatus(listId: String, itemId: String, status: ItemStatus)
    suspend fun deleteItem(listId: String, itemId: String)

    /** Après les courses : vide « Dans le caddie » et remet les articles reportés dans « À prendre ». */
    suspend fun finishShopping(listId: String)

    /** Ajoute la photo du ticket de caisse à la liste. */
    suspend fun addReceipt(listId: String, source: ReceiptSource, mimeType: String, fileName: String, data: ByteArray)

    suspend fun askQuestion(listId: String, text: String, itemId: String? = null)
    suspend fun answer(listId: String, questionId: String, text: String)

    /** Lien d'invitation à envoyer par WhatsApp (identifiant et clé de la liste après le #). */
    suspend fun inviteLink(listId: String): String

    /** Rejoint une liste à partir d'un lien d'invitation, sans validation par les autres. Renvoie l'id de la liste. */
    /**
     * Produits changés par plusieurs personnes pendant une coupure, détectés à la fusion
     * (conflits Automerge). Affichés avec un triangle d'alerte jusqu'à « Compris ».
     */
    fun observeConflicts(listId: String): Flow<List<ItemConflict>>
    suspend fun dismissConflicts(listId: String)

    suspend fun joinWithLink(link: String): String

    /** Partage sans propriétaire : n'importe quel membre actif peut faire ces actions, sur cette liste uniquement. */
    suspend fun removeMember(listId: String, deviceId: String)
    suspend fun leaveList(listId: String)
}

data class SyncState(
    val nearbyPeers: Int = 0,
    val relayConnected: Boolean = false,
    val lastSyncAt: Long? = null,
)
