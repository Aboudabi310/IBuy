package com.example.ibuy.ui.viewmodel

import android.app.Application
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.example.ibuy.data.local.BozzaInserzione
import com.example.ibuy.data.local.IBuyDatabase
import com.example.ibuy.data.local.ProfiloLocalDataSource
import com.example.ibuy.data.local.profiloDataStore
import com.example.ibuy.data.model.Annuncio
import com.example.ibuy.data.model.IndirizzoSpedizione
import com.example.ibuy.data.model.ProfiloUtente
import com.example.ibuy.data.remote.CategoryEntryDto
import com.example.ibuy.data.remote.IBuyRemoteDataSource
import com.example.ibuy.data.remote.PublicUserDto
import com.example.ibuy.data.remote.PurchaseConfirmationDto
import com.example.ibuy.data.remote.creaIBuyHttpClient
import com.example.ibuy.data.repository.AnnunciRepository
import com.example.ibuy.data.repository.ProfiloRepository
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.launch

data class FiltriVetrina(
    val categoria: String? = null,
    val testo: String = "",
    val modalitaConsegna: String? = null,
    val distanzaMaxKm: Double? = null,
    val latitudine: Double? = null,
    val longitudine: Double? = null
)

class IBuyViewModel(application: Application) : AndroidViewModel(application) {

    private val httpClient = creaIBuyHttpClient()

    private val remote = IBuyRemoteDataSource(httpClient)
    private val localProfilo = ProfiloLocalDataSource(application.profiloDataStore)
    private val database = IBuyDatabase.getInstance(application)

    private val profiloRepo = ProfiloRepository(remote, localProfilo)
    private val annunciRepo = AnnunciRepository(remote, database.annuncioDao(), profiloRepo)

    var profilo by mutableStateOf(ProfiloUtente())
        private set

    var annunciAttuali by mutableStateOf<List<Annuncio>>(emptyList())
        private set

    var filtriAttuali by mutableStateOf(FiltriVetrina())
        private set

    var nextBeforeCreatedAt by mutableStateOf<String?>(null)
        private set

    var isCaricamentoPagina by mutableStateOf(false)
        private set

    var categorieDisponibili by mutableStateOf<List<CategoryEntryDto>>(emptyList())
        private set

    var isLoading by mutableStateOf(true)
        private set

    var erroreRete by mutableStateOf<String?>(null)
        private set

    var isCreazioneLoading by mutableStateOf(false)
        private set

    var erroreCreazione by mutableStateOf<String?>(null)
        private set

    var isSalvataggioCartaLoading by mutableStateOf(false)
        private set

    var erroreSalvataggioCarta by mutableStateOf<String?>(null)
        private set

    var isAcquistoLoading by mutableStateOf(false)
        private set

    var erroreAcquisto by mutableStateOf<String?>(null)
        private set

    var ultimaConfermaAcquisto by mutableStateOf<PurchaseConfirmationDto?>(null)
        private set

    var venditoreSelezionato by mutableStateOf<PublicUserDto?>(null)
        private set

    var mieiAnnunci by mutableStateOf<List<Annuncio>>(emptyList())
        private set

    var storicoVendite by mutableStateOf<List<Annuncio>>(emptyList())
        private set

    var testoTerminiCompratore by mutableStateOf<String?>(null)
        private set

    var testoTerminiVenditore by mutableStateOf<String?>(null)
        private set

    var bozzaInserzione by mutableStateOf<BozzaInserzione?>(null)
        private set

    init {
        viewModelScope.launch {
            profiloRepo.profiloFlow.collect { nuovoProfilo ->
                profilo = nuovoProfilo
            }
        }
        viewModelScope.launch {
            localProfilo.bozzaInserzioneFlow.collect { bozza ->
                if (bozzaInserzione == null) bozzaInserzione = bozza
            }
        }
        caricaDatiIniziali()
    }

    fun salvaBozzaInserzione(bozza: BozzaInserzione) {
        bozzaInserzione = bozza
        viewModelScope.launch {
            runCatching { localProfilo.salvaBozzaInserzione(bozza) }
        }
    }

    fun svuotaBozzaInserzione() {
        bozzaInserzione = null
        viewModelScope.launch {
            runCatching { localProfilo.svuotaBozzaInserzione() }
        }
    }

    fun caricaDatiIniziali() {
        viewModelScope.launch {
            isLoading = true
            erroreRete = null
            try {
                val pagina = annunciRepo.caricaAnnunciVetrina(
                    category = filtriAttuali.categoria,
                    text = filtriAttuali.testo.ifBlank { null },
                    deliveryMethod = filtriAttuali.modalitaConsegna,
                    maxDistanceKm = filtriAttuali.distanzaMaxKm,
                    latitude = filtriAttuali.latitudine,
                    longitude = filtriAttuali.longitudine
                )
                annunciAttuali = pagina.annunci
                nextBeforeCreatedAt = pagina.nextBeforeCreatedAt

                categorieDisponibili = runCatching { annunciRepo.caricaCategorie() }
                    .getOrDefault(emptyList())
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                erroreRete = e.message ?: "Errore di connessione al server"
            } finally {
                isLoading = false
            }
        }
    }

    fun applicaFiltri(nuoviFiltri: FiltriVetrina) {
        filtriAttuali = nuoviFiltri
        caricaDatiIniziali()
    }

    fun caricaPaginaSuccessiva() {
        val cursor = nextBeforeCreatedAt ?: return
        if (isCaricamentoPagina || isLoading) return

        viewModelScope.launch {
            isCaricamentoPagina = true
            try {
                val pagina = annunciRepo.caricaAnnunciVetrina(
                    beforeCreatedAt = cursor,
                    category = filtriAttuali.categoria,
                    text = filtriAttuali.testo.ifBlank { null },
                    deliveryMethod = filtriAttuali.modalitaConsegna,
                    maxDistanceKm = filtriAttuali.distanzaMaxKm,
                    latitude = filtriAttuali.latitudine,
                    longitude = filtriAttuali.longitudine
                )
                annunciAttuali = (annunciAttuali + pagina.annunci).distinctBy { it.id }
                nextBeforeCreatedAt = pagina.nextBeforeCreatedAt
            } catch (e: CancellationException) {
                throw e
            } catch (_: Exception) {
                // Mantieni la lista corrente in caso di errore di paginazione
            } finally {
                isCaricamentoPagina = false
            }
        }
    }

    fun caricaProfiloVenditore(userId: Int) {
        viewModelScope.launch {
            venditoreSelezionato = runCatching {
                annunciRepo.caricaProfiloVenditore(userId)
            }.getOrNull()
        }
    }

    fun pubblicaAnnuncio(
        titolo: String,
        descrizione: String,
        prezzo: Double,
        categoriaId: String,
        modalitaConsegna: String,
        immagineBase64: String,
        latitude: Double? = null,
        longitude: Double? = null,
        onSuccess: () -> Unit
    ) {
        viewModelScope.launch {
            isCreazioneLoading = true
            erroreCreazione = null
            try {
                val nuovoAnnuncio = annunciRepo.pubblicaAnnuncio(
                    titolo = titolo,
                    descrizione = descrizione,
                    prezzo = prezzo,
                    categoriaId = categoriaId,
                    modalitaConsegna = modalitaConsegna,
                    immagineBase64 = immagineBase64,
                    latitude = latitude,
                    longitude = longitude
                )
                annunciAttuali = (listOf(nuovoAnnuncio) + annunciAttuali)
                    .distinctBy { it.id }
                mieiAnnunci = (listOf(nuovoAnnuncio) + mieiAnnunci)
                    .distinctBy { it.id }
                svuotaBozzaInserzione()
                onSuccess()
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                erroreCreazione = e.message ?: "Errore durante la pubblicazione"
            } finally {
                isCreazioneLoading = false
            }
        }
    }

    fun pulisciErroreCreazione() {
        erroreCreazione = null
    }

    fun ritiraAnnuncio(listingId: Int, onSuccess: () -> Unit = {}) {
        viewModelScope.launch {
            runCatching { annunciRepo.ritiraAnnuncio(listingId) }
                .onSuccess {
                    annunciAttuali = annunciAttuali.filterNot { it.id == listingId }
                    mieiAnnunci = mieiAnnunci.filterNot { it.id == listingId }
                    onSuccess()
                }
        }
    }

    fun acquistaAnnuncio(listingId: Int, onSuccess: (PurchaseConfirmationDto) -> Unit) {
        viewModelScope.launch {
            isAcquistoLoading = true
            erroreAcquisto = null
            try {
                val conferma = annunciRepo.acquistaAnnuncio(listingId)
                ultimaConfermaAcquisto = conferma
                annunciAttuali = annunciAttuali.filterNot { it.id == listingId }
                onSuccess(conferma)
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                erroreAcquisto = e.message ?: "Errore durante l'acquisto"
            } finally {
                isAcquistoLoading = false
            }
        }
    }

    fun salvaCartaCredito(
        intestatario: String,
        numeroQuattroCifre: String,
        mese: Int,
        anno: Int,
        cvv: String,
        onSuccess: () -> Unit
    ) {
        viewModelScope.launch {
            isSalvataggioCartaLoading = true
            erroreSalvataggioCarta = null
            try {
                profiloRepo.salvaCartaCredito(
                    intestatario = intestatario,
                    numeroQuattroCifre = numeroQuattroCifre,
                    mese = mese,
                    anno = anno,
                    cvv = cvv
                )
                onSuccess()
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                erroreSalvataggioCarta = e.message ?: "Errore durante il salvataggio della carta"
            } finally {
                isSalvataggioCartaLoading = false
            }
        }
    }

    fun aggiornaProfilo(
        nome: String? = null,
        cognome: String? = null,
        telefono: String? = null,
        iban: String? = null,
        immagineBase64: String? = null,
        indirizzo: IndirizzoSpedizione? = null,
        condizioniCompratore: Boolean? = null,
        condizioniVenditore: Boolean? = null
    ) {
        viewModelScope.launch {
            runCatching {
                profiloRepo.aggiornaDatiProfilo(
                    nome = nome,
                    cognome = cognome,
                    telefono = telefono,
                    immagineBase64 = immagineBase64,
                    iban = iban,
                    indirizzo = indirizzo,
                    condizioniCompratore = condizioniCompratore,
                    condizioniVenditore = condizioniVenditore
                )
            }
        }
    }

    fun caricaTerminiCompratore() {
        if (testoTerminiCompratore != null) return
        viewModelScope.launch {
            testoTerminiCompratore = runCatching {
                profiloRepo.caricaTerminiCompratore()
            }.getOrElse {
                "Impossibile caricare le condizioni del compratore."
            }
        }
    }

    fun caricaTerminiVenditore() {
        if (testoTerminiVenditore != null) return
        viewModelScope.launch {
            testoTerminiVenditore = runCatching {
                profiloRepo.caricaTerminiVenditore()
            }.getOrElse {
                "Impossibile caricare le condizioni del venditore."
            }
        }
    }

    fun caricaMieiAnnunci() {
        viewModelScope.launch {
            mieiAnnunci = runCatching { annunciRepo.caricaMieiAnnunci() }
                .getOrDefault(annunciAttuali.filter { it.sellerId == profilo.userId })
        }
    }

    fun caricaStoricoVendite() {
        viewModelScope.launch {
            storicoVendite = runCatching { annunciRepo.caricaMieVendite() }
                .getOrDefault(emptyList())
        }
    }

    override fun onCleared() {
        super.onCleared()
        httpClient.close()
    }
}