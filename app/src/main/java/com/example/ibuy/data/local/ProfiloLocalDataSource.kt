package com.example.ibuy.data.local

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.doublePreferencesKey
import androidx.datastore.preferences.core.intPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import com.example.ibuy.data.model.CartaCreditoSalvata
import com.example.ibuy.data.model.IndirizzoSpedizione
import com.example.ibuy.data.model.ModalitaConsegna
import com.example.ibuy.data.model.ProfiloUtente
import com.example.ibuy.data.remote.UserDto
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

val Context.profiloDataStore: DataStore<Preferences> by preferencesDataStore(name = "ibuy_profilo_prefs")

data class BozzaInserzione(
    val titolo: String = "",
    val descrizione: String = "",
    val prezzo: String = "",
    val categoriaId: String = "",
    val modalitaConsegna: String = ModalitaConsegna.A_MANO,
    val immagineBase64: String = "",
    val latitudine: Double? = null,
    val longitudine: Double? = null
)

class ProfiloLocalDataSource(
    private val dataStore: DataStore<Preferences>
) {
    private object Chiavi {
        val USER_ID = intPreferencesKey("user_id")
        val SESSION_ID = stringPreferencesKey("session_id")
        val NOME = stringPreferencesKey("nome")
        val COGNOME = stringPreferencesKey("cognome")
        val TELEFONO = stringPreferencesKey("telefono")
        val IMMAGINE_BASE64 = stringPreferencesKey("immagine_profilo_base64")
        val IBAN = stringPreferencesKey("iban")

        // Carta di credito salvata (MAI salvare il CVV in locale)
        val CARTA_INTESTATARIO = stringPreferencesKey("carta_intestatario")
        val CARTA_QUATTRO_CIFRE = stringPreferencesKey("carta_quattro_cifre")
        val CARTA_MESE = intPreferencesKey("carta_mese_int")
        val CARTA_ANNO = intPreferencesKey("carta_anno_int")

        // Indirizzo di spedizione
        val IND_VIA = stringPreferencesKey("ind_via")
        val IND_CAP = stringPreferencesKey("ind_cap")
        val IND_CITTA = stringPreferencesKey("ind_citta")
        val IND_PROVINCIA = stringPreferencesKey("ind_provincia")
        val IND_STATO = stringPreferencesKey("ind_stato")

        // Condizioni
        val COND_COMPRATORE = booleanPreferencesKey("cond_compratore")
        val COND_VENDITORE = booleanPreferencesKey("cond_venditore")

        // Bozza creazione inserzione (sopravvive alla chiusura del processo da parte del SO)
        val BOZZA_TITOLO = stringPreferencesKey("bozza_titolo")
        val BOZZA_DESCRIZIONE = stringPreferencesKey("bozza_descrizione")
        val BOZZA_PREZZO = stringPreferencesKey("bozza_prezzo")
        val BOZZA_CATEGORIA = stringPreferencesKey("bozza_categoria")
        val BOZZA_MODALITA = stringPreferencesKey("bozza_modalita")
        val BOZZA_IMMAGINE_BASE64 = stringPreferencesKey("bozza_immagine_base64")
        val BOZZA_LAT = doublePreferencesKey("bozza_lat")
        val BOZZA_LON = doublePreferencesKey("bozza_lon")
        val BOZZA_HAS_COORDS = booleanPreferencesKey("bozza_has_coords")
    }

    val profiloFlow: Flow<ProfiloUtente> = dataStore.data.map { prefs ->
        ProfiloUtente(
            userId = prefs[Chiavi.USER_ID] ?: 0,
            sessionId = prefs[Chiavi.SESSION_ID] ?: "",
            nome = prefs[Chiavi.NOME] ?: "",
            cognome = prefs[Chiavi.COGNOME] ?: "",
            telefono = prefs[Chiavi.TELEFONO] ?: "",
            immagineProfiloBase64 = prefs[Chiavi.IMMAGINE_BASE64] ?: "",
            iban = prefs[Chiavi.IBAN] ?: "",
            cartaCredito = CartaCreditoSalvata(
                intestatario = prefs[Chiavi.CARTA_INTESTATARIO] ?: "",
                ultimeQuattroCifre = prefs[Chiavi.CARTA_QUATTRO_CIFRE] ?: "",
                meseScadenza = prefs[Chiavi.CARTA_MESE] ?: 0,
                annoScadenza = prefs[Chiavi.CARTA_ANNO] ?: 0
            ),
            indirizzoSpedizione = IndirizzoSpedizione(
                via = prefs[Chiavi.IND_VIA] ?: "",
                cap = prefs[Chiavi.IND_CAP] ?: "",
                citta = prefs[Chiavi.IND_CITTA] ?: "",
                provincia = prefs[Chiavi.IND_PROVINCIA] ?: "",
                stato = prefs[Chiavi.IND_STATO] ?: "Italy"
            ),
            condizioniCompratoreAccettate = prefs[Chiavi.COND_COMPRATORE] ?: false,
            condizioniVenditoreAccettate = prefs[Chiavi.COND_VENDITORE] ?: false
        )
    }

    val bozzaInserzioneFlow: Flow<BozzaInserzione> = dataStore.data.map { prefs ->
        val hasCoords = prefs[Chiavi.BOZZA_HAS_COORDS] ?: false
        BozzaInserzione(
            titolo = prefs[Chiavi.BOZZA_TITOLO] ?: "",
            descrizione = prefs[Chiavi.BOZZA_DESCRIZIONE] ?: "",
            prezzo = prefs[Chiavi.BOZZA_PREZZO] ?: "",
            categoriaId = prefs[Chiavi.BOZZA_CATEGORIA] ?: "",
            modalitaConsegna = prefs[Chiavi.BOZZA_MODALITA] ?: ModalitaConsegna.A_MANO,
            immagineBase64 = prefs[Chiavi.BOZZA_IMMAGINE_BASE64] ?: "",
            latitudine = if (hasCoords) prefs[Chiavi.BOZZA_LAT] else null,
            longitudine = if (hasCoords) prefs[Chiavi.BOZZA_LON] else null
        )
    }

    suspend fun salvaSessione(userId: Int, sessionId: String) {
        dataStore.edit { prefs ->
            prefs[Chiavi.USER_ID] = userId
            prefs[Chiavi.SESSION_ID] = sessionId
        }
    }

    suspend fun sincronizzaDaServer(userDto: UserDto) {
        dataStore.edit { prefs ->
            prefs[Chiavi.USER_ID] = userDto.id
            prefs[Chiavi.NOME] = userDto.firstName ?: ""
            prefs[Chiavi.COGNOME] = userDto.lastName ?: ""
            prefs[Chiavi.TELEFONO] = userDto.phoneNumber ?: ""
            prefs[Chiavi.IMMAGINE_BASE64] = userDto.profilePicture ?: ""
            prefs[Chiavi.IBAN] = userDto.payoutIban ?: ""
            prefs[Chiavi.COND_COMPRATORE] = userDto.buyerTermsAccepted
            prefs[Chiavi.COND_VENDITORE] = userDto.sellerTermsAccepted

            val card = userDto.paymentCard
            if (card != null) {
                prefs[Chiavi.CARTA_INTESTATARIO] = card.cardholderName
                prefs[Chiavi.CARTA_QUATTRO_CIFRE] = card.number
                prefs[Chiavi.CARTA_MESE] = card.expirationMonth
                prefs[Chiavi.CARTA_ANNO] = card.expirationYear
            } else {
                prefs.remove(Chiavi.CARTA_INTESTATARIO)
                prefs.remove(Chiavi.CARTA_QUATTRO_CIFRE)
                prefs.remove(Chiavi.CARTA_MESE)
                prefs.remove(Chiavi.CARTA_ANNO)
            }

            userDto.shippingAddress?.let { addr ->
                prefs[Chiavi.IND_VIA] = addr.street
                prefs[Chiavi.IND_CAP] = addr.postalCode
                prefs[Chiavi.IND_CITTA] = addr.city
                prefs[Chiavi.IND_PROVINCIA] = addr.province
                prefs[Chiavi.IND_STATO] = addr.country
            }
        }
    }

    suspend fun salvaBozzaInserzione(bozza: BozzaInserzione) {
        dataStore.edit { prefs ->
            prefs[Chiavi.BOZZA_TITOLO] = bozza.titolo
            prefs[Chiavi.BOZZA_DESCRIZIONE] = bozza.descrizione
            prefs[Chiavi.BOZZA_PREZZO] = bozza.prezzo
            prefs[Chiavi.BOZZA_CATEGORIA] = bozza.categoriaId
            prefs[Chiavi.BOZZA_MODALITA] = bozza.modalitaConsegna
            prefs[Chiavi.BOZZA_IMMAGINE_BASE64] = bozza.immagineBase64
            if (bozza.latitudine != null && bozza.longitudine != null) {
                prefs[Chiavi.BOZZA_LAT] = bozza.latitudine
                prefs[Chiavi.BOZZA_LON] = bozza.longitudine
                prefs[Chiavi.BOZZA_HAS_COORDS] = true
            } else {
                prefs.remove(Chiavi.BOZZA_LAT)
                prefs.remove(Chiavi.BOZZA_LON)
                prefs[Chiavi.BOZZA_HAS_COORDS] = false
            }
        }
    }

    suspend fun svuotaBozzaInserzione() {
        dataStore.edit { prefs ->
            prefs.remove(Chiavi.BOZZA_TITOLO)
            prefs.remove(Chiavi.BOZZA_DESCRIZIONE)
            prefs.remove(Chiavi.BOZZA_PREZZO)
            prefs.remove(Chiavi.BOZZA_CATEGORIA)
            prefs.remove(Chiavi.BOZZA_MODALITA)
            prefs.remove(Chiavi.BOZZA_IMMAGINE_BASE64)
            prefs.remove(Chiavi.BOZZA_LAT)
            prefs.remove(Chiavi.BOZZA_LON)
            prefs[Chiavi.BOZZA_HAS_COORDS] = false
        }
    }
}