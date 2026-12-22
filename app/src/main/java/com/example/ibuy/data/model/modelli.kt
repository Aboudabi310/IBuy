package com.example.ibuy.data.model

object ModalitaConsegna {
    const val A_MANO = "pickup"
    const val PER_POSTA = "mail"
}

data class IndirizzoSpedizione( //salvata nell'ordine corretto in IndirizzoSpedizione dentro Profilo Utente
    val via: String = "",
    val cap: String = "",
    val citta: String = "",
    val provincia: String = "",
    val stato: String = "Italy"
) {
    val isCompleto: Boolean
        get() = via.isNotBlank() &&
                cap.isNotBlank() &&
                citta.isNotBlank() &&
                provincia.isNotBlank() &&
                stato.isNotBlank()
}

data class CartaCreditoSalvata(
    val intestatario: String = "",
    val ultimeQuattroCifre: String = "",
    val meseScadenza: Int = 0,
    val annoScadenza: Int = 0
) {
    val isPresente: Boolean
        get() = ultimeQuattroCifre.isNotBlank() &&
                intestatario.isNotBlank()

}

data class ProfiloUtente(
    val userId: Int = 0,
    val sessionId: String = "",
    val nome: String = "",
    val cognome: String = "",
    val telefono: String = "",
    val immagineProfiloBase64: String = "",
    val iban: String = "",
    val cartaCredito: CartaCreditoSalvata = CartaCreditoSalvata(),
    val indirizzoSpedizione: IndirizzoSpedizione = IndirizzoSpedizione(),
    val condizioniCompratoreAccettate: Boolean = false, //aggiorna a server  attraverso  PATCH/users/me quanto diventa true
    val condizioniVenditoreAccettate: Boolean = false //aggiorna a server  attraverso  PATCH/users/me quando diventa  true
) {
    val isProntoPerVendere: Boolean  // il permesso finale una volta controllata  che siano tutte e 6 gli ingredienti pronti
        get() = nome.isNotBlank() &&
                cognome.isNotBlank() &&
                immagineProfiloBase64.isNotBlank() &&
                telefono.isNotBlank() &&
                iban.length == 10 &&
                condizioniVenditoreAccettate

    val isProntoPerComprare: Boolean // il permesso finale una volta controllata  che siano tutte e 6 gli ingredienti pronti
        get() = nome.isNotBlank() &&
                cognome.isNotBlank() &&
                cartaCredito.isPresente &&
                condizioniCompratoreAccettate
}

data class Annuncio(
    val id: Int,
    val sellerId: Int,
    val category: String,
    val title: String,
    val description: String,
    val price: Double,
    val image: String? = null,
    val deliveryMethod: String = ModalitaConsegna.PER_POSTA,
    val latitude: Double? = null,
    val longitude: Double? = null,
    val createdAt: String = ""
)

data class CategoriaApi(
    val id: String,
    val name: String
)