package fr.pascal.listecourses.data

/**
 * Modèle de données (voir README, section « Modèle de données »).
 *
 * Il n'y a pas de serveur central : chaque liste est un document Automerge (CRDT)
 * stocké sur chaque téléphone participant, et fusionné à chaque mouvement reçu.
 * Les dates sont en millisecondes depuis 1970 (heure du téléphone qui a fait l'action).
 */

data class ShoppingList(
    val id: String = "",
    /** Nom affiché, renommable par n'importe quel participant. */
    val name: String = "",
    val createdAt: Long = 0,
    /** Id de la liste qui a servi de base, quand la liste a été créée à partir d'une autre. */
    val basedOn: String? = null,
    /** Participants, indexés par identifiant de téléphone. */
    val members: Map<String, ListMember> = emptyMap(),
    val items: Map<String, ShoppingItem> = emptyMap(),
    val messages: List<ListMessage> = emptyList(),
    /** Cache des produits scannés, partagé entre participants (étape 4). */
    val products: Map<String, ProductInfo> = emptyMap(),
    /** Photos du ticket de caisse (usage à définir plus tard). */
    val receipts: List<ReceiptPhoto> = emptyList(),
)

data class ReceiptPhoto(
    val id: String = "",
    val addedBy: String = "",
    val addedAt: Long = 0,
    /** D'où vient le ticket : appareil photo, galerie, ou fichier importé (image ou PDF). */
    val source: ReceiptSource = ReceiptSource.CAMERA,
    /** "image/jpeg", "image/png" ou "application/pdf". */
    val mimeType: String = "image/jpeg",
    val fileName: String = "",
    /** Contenu compressé, partagé avec la liste comme le reste. */
    val data: ByteArray = ByteArray(0),
)

enum class ReceiptSource { CAMERA, GALLERY, FILE }

data class ListMember(
    val name: String = "",
    val joinedAt: Long = 0,
    /** Pas de propriétaire : n'importe quel membre ACTIVE peut changer l'état d'un autre. */
    val state: MemberState = MemberState.ACTIVE,
    /** Qui a changé l'état en dernier (deviceId), et quand. */
    val stateBy: String = "",
    val stateAt: Long = 0,
)

/** On devient ACTIVE dès qu'on ouvre le lien d'invitation (pas de validation). */
enum class MemberState { ACTIVE, REMOVED }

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
    val brand: String? = null,
    /** Quantité exprimée dans [unit] (grammes et millilitres stockés tels quels, pas en kg / L). */
    val quantity: Double = 1.0,
    val unit: QuantityUnit = QuantityUnit.PIECE,
    val barcode: String? = null,
    val addedBy: String = "",
    val createdAt: Long = 0,
    /** À prendre, dans le caddie, ou reporté (absent du magasin, à prendre ailleurs). */
    val status: ItemStatus = ItemStatus.TO_BUY,
    /** Qui a changé le statut en dernier, et quand (« pris par Sophie · 10:42 »). */
    val statusBy: String? = null,
    val statusByName: String? = null,
    val statusAt: Long? = null,
)

enum class MessageKind { QUESTION, ANSWER }

/** Message de la messagerie de la liste : une question est envoyée à tous, tout le monde peut répondre. */
data class ListMessage(
    val id: String = "",
    val authorId: String = "",
    val authorName: String = "",
    val at: Long = 0,
    val text: String = "",
    val kind: MessageKind = MessageKind.QUESTION,
    /** Article concerné, facultatif. */
    val itemId: String? = null,
    /** Pour une réponse : l'id de la question. */
    val replyTo: String? = null,
)

data class ProductInfo(
    val name: String = "",
    val brand: String? = null,
    val imageUrl: String? = null,
    val quantity: Double? = null,
    val unit: QuantityUnit? = null,
    /** Base d'où vient l'info (« Open Food Facts »…), affichée pour respecter la licence. */
    val source: String = "",
)

/** Un produit changé par plusieurs personnes pendant une coupure réseau (gardé localement, pas synchronisé). */
data class ItemConflict(
    val itemId: String,
    /** Chaque changement concurrent : qui, quoi. */
    val changes: List<Pair<String, String>>,
    /** Nom de la personne dont le changement a été gardé (le plus récent). */
    val keptFrom: String,
)
