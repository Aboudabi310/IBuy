package com.example.ibuy.data.repository

import com.example.ibuy.data.local.ProfiloLocalDataSource
import com.example.ibuy.data.model.IndirizzoSpedizione
import com.example.ibuy.data.model.ProfiloUtente
import com.example.ibuy.data.remote.AddressDto
import com.example.ibuy.data.remote.IBuyRemoteDataSource
import com.example.ibuy.data.remote.PaymentCardInputDto
import com.example.ibuy.data.remote.UserUpdateParamsDto
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock

class ProfiloRepository(
    private val remote: IBuyRemoteDataSource,   // Parla con lo Swagger (rete)
    private val local: ProfiloLocalDataSource   // Parla con DataStore (disco telefono)
) {
    // Canale continuo che il ViewModel osserva: quando DataStore cambia, emette il nuovo profilo
    val profiloFlow: Flow<ProfiloUtente> = local.profiloFlow

    // Lucchetto asincrono per evitare che due coroutine parallele registrino due utenti al primo avvio
    private val sessioneMutex = Mutex()

    // PUNTO 1: restituisce un sessionId valido; se manca, registra l'utente una sola volta
    suspend fun ottieniSessioneValida(): String = sessioneMutex.withLock {
        val attuale = local.profiloFlow.first()

        if (attuale.sessionId.isNotBlank()) {
            return@withLock attuale.sessionId
        }

        // Primo avvio: crea un nuovo utente sul server (POST /users)
        val nuova = remote.registraUtente()

        // Salva subito userId e sessionId su DataStore per i prossimi avvii
        local.salvaSessione(nuova.userId, nuova.sessionId)

        // Scarica il profilo completo appena creato dal server e lo allinea in locale
        val profiloServer = remote.getMioProfilo(nuova.sessionId)
        local.sincronizzaDaServer(profiloServer)

        nuova.sessionId
    }

    // PUNTO 2: aggiorna i dati del profilo sul server e riallinea DataStore
    suspend fun aggiornaDatiProfilo(
        nome: String? = null,
        cognome: String? = null,
        telefono: String? = null,
        immagineBase64: String? = null,
        iban: String? = null,
        indirizzo: IndirizzoSpedizione? = null,
        condizioniCompratore: Boolean? = null,
        condizioniVenditore: Boolean? = null
    ) {
        val sessionId = ottieniSessioneValida()

        val body = UserUpdateParamsDto(
            firstName = nome?.trim()?.takeIf { it.isNotBlank() },
            lastName = cognome?.trim()?.takeIf { it.isNotBlank() },
            phoneNumber = telefono?.trim()?.takeIf { it.isNotBlank() },
            profilePicture = immagineBase64?.takeIf { it.isNotBlank() },
            payoutIban = iban?.trim()?.uppercase()?.takeIf { it.isNotBlank() },
            shippingAddress = indirizzo?.takeIf { it.isCompleto }?.let {
                AddressDto(
                    street = it.via.trim(),
                    postalCode = it.cap.trim(),
                    city = it.citta.trim(),
                    province = it.provincia.trim(),
                    country = it.stato.trim()
                )
            },
            buyerTermsAccepted = condizioniCompratore,
            sellerTermsAccepted = condizioniVenditore
        )

        val aggiornato = remote.aggiornaMioProfilo(sessionId, body)
        local.sincronizzaDaServer(aggiornato)
    }

    // PUNTO 3: invia la carta (col CVV) al server per verifica,
    // poi salva in DataStore solo i dati restituiti dal server (ultime 4 cifre, senza CVV)
    suspend fun salvaCartaCredito(
        intestatario: String,
        numeroQuattroCifre: String,
        mese: Int,
        anno: Int,
        cvv: String
    ) {
        val sessionId = ottieniSessioneValida()

        val body = UserUpdateParamsDto(
            paymentCard = PaymentCardInputDto(
                number = numeroQuattroCifre.trim(),
                cardholderName = intestatario.trim(),
                expirationMonth = mese,
                expirationYear = anno,
                securityCode = cvv.trim()
            )
        )

        val aggiornato = remote.aggiornaMioProfilo(sessionId, body)
        local.sincronizzaDaServer(aggiornato)
    }

    // PUNTO 4: scarica il testo delle condizioni d'uso dal server
    suspend fun caricaTerminiCompratore(): String {
        val sessionId = ottieniSessioneValida()
        return remote.getTerminiAcquirente(sessionId)
    }

    suspend fun caricaTerminiVenditore(): String {
        val sessionId = ottieniSessioneValida()
        return remote.getTerminiVenditore(sessionId)
    }
}