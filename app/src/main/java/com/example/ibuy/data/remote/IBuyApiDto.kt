package com.example.ibuy.data.remote

import com.example.ibuy.data.model.Annuncio
import kotlinx.serialization.Serializable

// =====================================================================
// 1. USERS
// =====================================================================

// Chiamata: POST /users (Register a user)
// Direzione: [ENTRATA - Response] -> Il server crea l'utente e ci restituisce ID e token di sessione
@Serializable
data class UserSessionDto(
    val userId: Int,
    val sessionId: String
)

// Chiamate: GET /users/me  e  PATCH /users/me
// Direzione: [ENTRATA - Response] -> Sotto-oggetto "paymentCard" restituito dal server (senza CVV)
@Serializable
data class PaymentCardDto(
    val number: String,
    val cardholderName: String,
    val expirationMonth: Int,
    val expirationYear: Int
)

// Chiamata: PATCH /users/me (Update my profile)
// Direzione: [USCITA - Request Body] -> Sotto-oggetto "paymentCard" inviato al server (include il CVV)
@Serializable
data class PaymentCardInputDto(
    val number: String,
    val cardholderName: String,
    val expirationMonth: Int,
    val expirationYear: Int,
    val securityCode: String
)

// Chiamate: GET /users/me [ENTRATA]  e  PATCH /users/me [USCITA / ENTRATA]
// Direzione: Entrambe -> Sotto-oggetto "shippingAddress" dentro il profilo
@Serializable
data class AddressDto(
    val street: String,
    val postalCode: String,
    val city: String,
    val province: String,
    val country: String
)

// Chiamate: GET /users/me (Get my profile)  e  PATCH /users/me (Update my profile)
// Direzione: [ENTRATA - Response] -> Il profilo completo che il server ci rimanda indietro
@Serializable
data class UserDto(
    val id: Int,
    val firstName: String? = null,
    val lastName: String? = null,
    val profilePicture: String? = null,
    val phoneNumber: String? = null,
    val payoutIban: String? = null,
    val paymentCard: PaymentCardDto? = null,
    val shippingAddress: AddressDto? = null,
    val buyerTermsAccepted: Boolean = false,
    val sellerTermsAccepted: Boolean = false
)

// Chiamata: PATCH /users/me (Update my profile) lo usiamo per aggiornare un utente
// Direzione: [USCITA - Request Body] -> I campi che inviamo per aggiornare il profilo (tutti opzionali)
@Serializable
data class UserUpdateParamsDto(
    val firstName: String? = null,
    val lastName: String? = null,
    val profilePicture: String? = null,
    val phoneNumber: String? = null,
    val payoutIban: String? = null,
    val paymentCard: PaymentCardInputDto? = null,
    val shippingAddress: AddressDto? = null,
    val buyerTermsAccepted: Boolean? = null,
    val sellerTermsAccepted: Boolean? = null
)

// Chiamata: GET /users/{userId} (Get a user's public profile)
// Direzione: [ENTRATA - Response] -> Dati pubblici del venditore mostrati nei dettagli prodotto
@Serializable
data class PublicUserDto(
    val id: Int,
    val firstName: String? = null,
    val lastName: String? = null,
    val profilePicture: String? = null,
    val phoneNumber: String? = null
)

// =====================================================================
// 2. LISTINGS (Annunci)
// =====================================================================

// Sotto-oggetto "pickup" dentro DeliveryDto (solo quando method = "pickup")
@Serializable
data class PickupLocationDto(
    val latitude: Double,
    val longitude: Double
)

// Chiamate: POST /listings [USCITA]  e  GET /listings/{listingId} / POST /listings [ENTRATA]
// Direzione: Entrambe -> Sotto-oggetto "delivery" dentro ogni annuncio
@Serializable
data class DeliveryDto(
    val method: String, // "mail" oppure "pickup"
    val pickup: PickupLocationDto? = null
)

// Chiamate: GET /listings/{listingId} (Get a listing)  e  POST /listings (Create a listing)
// Direzione: [ENTRATA - Response] -> L'annuncio completo con id, sellerId e createdAt restituito dal server
@Serializable
data class ListingDto( //listing = annuncio
    val id: Int,
    val sellerId: Int,
    val category: String,
    val title: String,
    val description: String = "",
    val price: Double,
    val image: String? = null,
    val delivery: DeliveryDto,
    val createdAt: String
) {
    // Converte il DTO di rete nel modello pulito usato da Room e dalla UI
    fun toAnnuncio(): Annuncio = Annuncio(
        id = id,
        sellerId = sellerId,
        category = category,
        title = title,
        description = description,
        price = price,
        image = image,
        deliveryMethod = delivery.method,
        latitude = delivery.pickup?.latitude,
        longitude = delivery.pickup?.longitude,
        createdAt = createdAt
    )
}

// Chiamata: POST /listings (Create a listing)
// Direzione: [USCITA - Request Body] -> I dati dell'inserzione che spediamo al server per pubblicarla
@Serializable
data class ListingInputDto(
    val category: String,
    val title: String,
    val description: String,
    val price: Double,
    val image: String? = null,
    val delivery: DeliveryDto
)

// Chiamata: GET /listings (List active listings - Vetrina e Filtri)
// Direzione: [ENTRATA - Response] -> Lista paginata di soli ID numerici + cursore per la pagina dopo
@Serializable
data class ListingPageDto(
    val limit: Int,
    val beforeCreatedAt: String? = null,
    val nextBeforeCreatedAt: String? = null,
    val results: List<Int> = emptyList()
)

// Chiamate: GET /users/me/listings (List my active listings)  e  GET /purchases/sales (List my sales)
// Direzione: [ENTRATA - Response] -> Totale e lista di soli ID dei tuoi annunci attivi o venduti
@Serializable
data class IdListResponseDto(
    val userId: Int,
    val total: Int,
    val results: List<Int> = emptyList()
)

// =====================================================================
// 3. PURCHASES, CATEGORIES, TERMS & ERRORI
// =====================================================================

// Chiamata: POST /purchases (Buy a listing)
// Direzione: [USCITA - Request Body] -> L'ID dell'annuncio che vuoi comprare
@Serializable
data class PurchaseInputDto(
    val listingId: Int
)

// Chiamata: POST /purchases (Buy a listing)
// Direzione: [ENTRATA - Response] -> Ricevuta di acquisto con data vendita e telefono venditore
@Serializable
data class PurchaseConfirmationDto(
    val listingId: Int,
    val soldAt: String,
    val sellerPhoneNumber: String? = null
)

// Chiamata: GET /categories (List categories)
// Direzione: [ENTRATA - Response] -> Singola categoria dentro la lista "results"
@Serializable
data class CategoryEntryDto(
    val id: String,
    val name: String
)

// Chiamata: GET /categories (List categories)
// Direzione: [ENTRATA - Response] -> L'oggetto radice che contiene l'array "results"
@Serializable
data class CategoriesResponseDto(
    val results: List<CategoryEntryDto> = emptyList()
)

// Chiamate: GET /terms/buyer  e  GET /terms/seller
// Direzione: [ENTRATA - Response] -> Il testo delle condizioni d'uso restituito dal server
@Serializable
data class TermsResponseDto(
    val text: String
)

// Chiamate: Qualsiasi endpoint quando fallisce (400, 403, 404)
// Direzione: [ENTRATA - Error Response] -> Codice e messaggio di errore restituiti dal server
@Serializable
data class ApiErrorDto(
    val code: String? = null,
    val message: String? = null,
    val details: Map<String, String>? = null
)