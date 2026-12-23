package com.example.ibuy.ui.navigation

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.lifecycle.viewmodel.compose.viewModel
import com.example.ibuy.data.model.ModalitaConsegna
import com.example.ibuy.ui.screens.CartaCreditoSchermata
import com.example.ibuy.ui.screens.CreaInserzioneSchermata
import com.example.ibuy.ui.screens.DettagliSchermata
import com.example.ibuy.ui.screens.EliminaAnnuncioAttivoSchermata
import com.example.ibuy.ui.screens.FiltriSchermata
import com.example.ibuy.ui.screens.MieiAnnunciSchermata
import com.example.ibuy.ui.screens.ProfiloSchermata
import com.example.ibuy.ui.screens.StoricoSchermata
import com.example.ibuy.ui.screens.VetrinaSchermata
import com.example.ibuy.ui.viewmodel.IBuyViewModel

// Elenco di tutte le schermate dell'app
sealed interface SchermataIBuy {
    data object Vetrina : SchermataIBuy
    data class Dettagli(val prodottoId: Int) : SchermataIBuy
    data class EliminaAnnuncio(val prodottoId: Int) : SchermataIBuy
    data class ConfermaAcquisto(
        val titoloProdotto: String,
        val modalitaConsegna: String,
        val telefonoVenditore: String?,
        val indirizzoSpedizione: String?
    ) : SchermataIBuy
    data object CreaInserzione : SchermataIBuy
    data object Filtri : SchermataIBuy
    data object Profilo : SchermataIBuy
    data object CartaCredito : SchermataIBuy
    data object Storico : SchermataIBuy
    data object MieiAnnunci : SchermataIBuy
}

@Composable
fun NavigazioneIBuy(
    modifier: Modifier = Modifier,
    viewModel: IBuyViewModel = viewModel()
) {
    // Pila di schermate visitate: si parte sempre dalla Vetrina
    val cronologia = remember {
        mutableStateListOf<SchermataIBuy>(SchermataIBuy.Vetrina)
    }

    fun apriSchermata(nuova: SchermataIBuy) {
        cronologia.add(nuova)
    }

    fun tornaIndietro() {
        if (cronologia.size > 1) {
            cronologia.removeAt(cronologia.lastIndex)
        }
    }

    // Gestisce il tasto indietro del telefono
    BackHandler(enabled = cronologia.size > 1) {
        tornaIndietro()
    }

    val profilo = viewModel.profilo
    val mioUserId = profilo.userId
    val cartaSalvata = profilo.cartaCredito

    Box(modifier = modifier.fillMaxSize()) {
        when (val schermataAttuale = cronologia.last()) {

            is SchermataIBuy.Vetrina -> {
                VetrinaSchermata(
                    prodotti = viewModel.annunciAttuali,
                    onSelezionaProdotto = { prodottoId ->
                        apriSchermata(SchermataIBuy.Dettagli(prodottoId))
                    },
                    onApriFiltri = {
                        apriSchermata(SchermataIBuy.Filtri)
                    },
                    onApriProfilo = {
                        apriSchermata(SchermataIBuy.Profilo)
                    },
                    onCreaInserzione = {
                        viewModel.pulisciErroreCreazione()
                        apriSchermata(SchermataIBuy.CreaInserzione)
                    },
                    onCaricaAltri = {
                        viewModel.caricaPaginaSuccessiva()
                    }
                )

                if (viewModel.isLoading) {
                    CircularProgressIndicator(modifier = Modifier.align(Alignment.Center))
                } else if (viewModel.erroreRete != null) {
                    Text(
                        text = viewModel.erroreRete!!,
                        color = MaterialTheme.colorScheme.error,
                        modifier = Modifier
                            .align(Alignment.Center)
                            .padding(24.dp)
                    )
                }
            }

            is SchermataIBuy.Dettagli -> {
                // Cerca il prodotto sia nella vetrina che nei miei annunci
                val prodotto = viewModel.annunciAttuali.find { it.id == schermataAttuale.prodottoId }
                    ?: viewModel.mieiAnnunci.find { it.id == schermataAttuale.prodottoId }

                // Quando si apre la schermata, scarica nome e foto del venditore
                LaunchedEffect(prodotto?.sellerId) {
                    val sellerId = prodotto?.sellerId ?: return@LaunchedEffect
                    viewModel.caricaProfiloVenditore(sellerId)
                }

                DettagliSchermata(
                    prodotto = prodotto,
                    venditore = viewModel.venditoreSelezionato,
                    profiloAcquirente = profilo,
                    mioUserId = mioUserId,
                    isAcquistoLoading = viewModel.isAcquistoLoading,
                    erroreAcquisto = viewModel.erroreAcquisto,
                    onTornaIndietro = { tornaIndietro() },
                    onAcquista = { listingId ->
                        if (prodotto == null) return@DettagliSchermata
                        viewModel.acquistaAnnuncio(listingId) { conferma ->
                            val indirizzo = profilo.indirizzoSpedizione
                            val indirizzoTesto = if (indirizzo.isCompleto) {
                                "${indirizzo.via}, ${indirizzo.cap} ${indirizzo.citta} (${indirizzo.provincia}), ${indirizzo.stato}"
                            } else {
                                null
                            }

                            // Mostra la schermata di conferma acquisto
                            apriSchermata(
                                SchermataIBuy.ConfermaAcquisto(
                                    titoloProdotto = prodotto.title,
                                    modalitaConsegna = prodotto.deliveryMethod,
                                    telefonoVenditore = conferma.sellerPhoneNumber,
                                    indirizzoSpedizione = indirizzoTesto
                                )
                            )
                        }
                    }
                )
            }

            is SchermataIBuy.ConfermaAcquisto -> {
                ConfermaAcquistoSchermata(
                    titoloProdotto = schermataAttuale.titoloProdotto,
                    modalitaConsegna = schermataAttuale.modalitaConsegna,
                    telefonoVenditore = schermataAttuale.telefonoVenditore,
                    indirizzoSpedizione = schermataAttuale.indirizzoSpedizione,
                    onTornaAllaVetrina = {
                        cronologia.clear()
                        cronologia.add(SchermataIBuy.Vetrina)
                    }
                )
            }

            is SchermataIBuy.CreaInserzione -> {
                CreaInserzioneSchermata(
                    categorie = viewModel.categorieDisponibili,
                    isLoading = viewModel.isCreazioneLoading,
                    messaggioErrore = viewModel.erroreCreazione,
                    bozzaIniziale = viewModel.bozzaInserzione,
                    onSalvaBozza = { bozza -> viewModel.salvaBozzaInserzione(bozza) },
                    onPubblica = { titolo, descrizione, prezzo, categoriaId, modalitaConsegna, immagineBase64, latitudine, longitudine ->
                        viewModel.pubblicaAnnuncio(
                            titolo = titolo,
                            descrizione = descrizione,
                            prezzo = prezzo,
                            categoriaId = categoriaId,
                            modalitaConsegna = modalitaConsegna,
                            immagineBase64 = immagineBase64,
                            latitude = latitudine,
                            longitude = longitudine,
                            onSuccess = { tornaIndietro() }
                        )
                    },
                    onTornaIndietro = { tornaIndietro() }
                )
            }

            is SchermataIBuy.Filtri -> {
                FiltriSchermata(
                    filtriAttuali = viewModel.filtriAttuali,
                    categorie = viewModel.categorieDisponibili,
                    onApplicaFiltri = { nuoviFiltri ->
                        viewModel.applicaFiltri(nuoviFiltri)
                    },
                    onTornaIndietro = { tornaIndietro() }
                )
            }

            is SchermataIBuy.Profilo -> {
                ProfiloSchermata(
                    profilo = profilo,
                    cartaSalvata = cartaSalvata,
                    testoTerminiCompratore = viewModel.testoTerminiCompratore,
                    testoTerminiVenditore = viewModel.testoTerminiVenditore,
                    onSalvaDatiBase = { nome, cognome, telefono, iban ->
                        viewModel.aggiornaProfilo(
                            nome = nome,
                            cognome = cognome,
                            telefono = telefono,
                            iban = iban
                        )
                    },
                    onSalvaFotoProfilo = { immagineBase64 ->
                        viewModel.aggiornaProfilo(immagineBase64 = immagineBase64)
                    },
                    onSalvaIndirizzo = { nuovoIndirizzo ->
                        viewModel.aggiornaProfilo(indirizzo = nuovoIndirizzo)
                    },
                    onAggiornaTerminiCompratore = { accettato ->
                        viewModel.aggiornaProfilo(condizioniCompratore = accettato)
                    },
                    onAggiornaTerminiVenditore = { accettato ->
                        viewModel.aggiornaProfilo(condizioniVenditore = accettato)
                    },
                    onVisualizzaTerminiCompratore = {
                        viewModel.caricaTerminiCompratore()
                    },
                    onVisualizzaTerminiVenditore = {
                        viewModel.caricaTerminiVenditore()
                    },
                    onApriCartaCredito = { apriSchermata(SchermataIBuy.CartaCredito) },
                    onTornaIndietro = { tornaIndietro() },
                    onApriStorico = {
                        viewModel.caricaStoricoVendite()
                        apriSchermata(SchermataIBuy.Storico)
                    },
                    onApriMieiAnnunci = {
                        viewModel.caricaMieiAnnunci()
                        apriSchermata(SchermataIBuy.MieiAnnunci)
                    }
                )
            }

            is SchermataIBuy.CartaCredito -> {
                CartaCreditoSchermata(
                    cartaAttuale = cartaSalvata,
                    isLoading = viewModel.isSalvataggioCartaLoading,
                    messaggioErrore = viewModel.erroreSalvataggioCarta,
                    onSalvaCarta = { intestatario, numero, mese, anno, cvv ->
                        viewModel.salvaCartaCredito(
                            intestatario = intestatario,
                            numeroQuattroCifre = numero,
                            mese = mese,
                            anno = anno,
                            cvv = cvv,
                            onSuccess = { tornaIndietro() }
                        )
                    },
                    onTornaIndietro = { tornaIndietro() }
                )
            }

            is SchermataIBuy.Storico -> {
                StoricoSchermata(
                    prodotti = viewModel.storicoVendite,
                    onTornaIndietro = { tornaIndietro() }
                )
            }

            is SchermataIBuy.MieiAnnunci -> {
                MieiAnnunciSchermata(
                    prodotti = viewModel.mieiAnnunci.ifEmpty {
                        viewModel.annunciAttuali.filter { it.sellerId == mioUserId }
                    },
                    onTornaIndietro = { tornaIndietro() },
                    onSelezionaAnnuncio = { prodottoId ->
                        apriSchermata(SchermataIBuy.EliminaAnnuncio(prodottoId))
                    }
                )
            }

            is SchermataIBuy.EliminaAnnuncio -> {
                val prodotto = viewModel.mieiAnnunci.find { it.id == schermataAttuale.prodottoId }
                    ?: viewModel.annunciAttuali.find { it.id == schermataAttuale.prodottoId }

                EliminaAnnuncioAttivoSchermata(
                    prodotto = prodotto,
                    onTornaIndietro = { tornaIndietro() },
                    onElimina = { listingId ->
                        viewModel.ritiraAnnuncio(listingId) {
                            tornaIndietro()
                        }
                    }
                )
            }
        }
    }
}

// Schermata semplice di conferma acquisto
@Composable
private fun ConfermaAcquistoSchermata(
    titoloProdotto: String,
    modalitaConsegna: String,
    telefonoVenditore: String?,
    indirizzoSpedizione: String?,
    onTornaAllaVetrina: () -> Unit
) {
    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(24.dp),
        verticalArrangement = Arrangement.Center,
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Text(
            text = "Acquisto confermato!",
            style = MaterialTheme.typography.headlineMedium,
            fontWeight = FontWeight.Bold
        )
        Spacer(modifier = Modifier.height(12.dp))
        Text(
            text = "Hai acquistato: $titoloProdotto",
            style = MaterialTheme.typography.titleMedium
        )
        Spacer(modifier = Modifier.height(16.dp))

        if (modalitaConsegna == ModalitaConsegna.A_MANO) {
            Text(
                text = "Consegna a mano",
                style = MaterialTheme.typography.titleSmall,
                fontWeight = FontWeight.Bold
            )
            if (!telefonoVenditore.isNullOrBlank()) {
                Spacer(modifier = Modifier.height(6.dp))
                Text(
                    text = "Telefono venditore: $telefonoVenditore",
                    style = MaterialTheme.typography.bodyLarge
                )
            }
        } else {
            Text(
                text = "Spedizione per posta",
                style = MaterialTheme.typography.titleSmall,
                fontWeight = FontWeight.Bold
            )
            if (!indirizzoSpedizione.isNullOrBlank()) {
                Spacer(modifier = Modifier.height(6.dp))
                Text(
                    text = "Indirizzo: $indirizzoSpedizione",
                    style = MaterialTheme.typography.bodyMedium
                )
            }
        }

        Spacer(modifier = Modifier.height(24.dp))
        Button(
            onClick = onTornaAllaVetrina,
            modifier = Modifier.fillMaxWidth()
        ) {
            Text(text = "Torna alla vetrina")
        }
    }
}