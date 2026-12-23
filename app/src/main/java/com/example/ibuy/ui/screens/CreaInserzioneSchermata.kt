package com.example.ibuy.ui.screens

import android.Manifest
import android.annotation.SuppressLint
import android.content.Context
import android.content.pm.PackageManager
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.net.Uri
import android.util.Base64
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.Image
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.RadioButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.core.content.ContextCompat
import com.example.ibuy.data.local.BozzaInserzione
import com.example.ibuy.data.model.ModalitaConsegna
import com.example.ibuy.data.remote.CategoryEntryDto
import com.google.android.gms.location.LocationServices
import com.google.android.gms.location.Priority
import com.google.android.gms.tasks.CancellationTokenSource
import java.io.ByteArrayOutputStream

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun CreaInserzioneSchermata(
    categorie: List<CategoryEntryDto>,
    isLoading: Boolean,
    messaggioErrore: String?,
    bozzaIniziale: BozzaInserzione? = null,
    onSalvaBozza: (BozzaInserzione) -> Unit = {},
    onPubblica: (
        titolo: String,
        descrizione: String,
        prezzo: Double,
        categoriaId: String,
        modalitaConsegna: String,
        immagineBase64: String,
        latitudine: Double?,
        longitudine: Double?
    ) -> Unit,
    onTornaIndietro: () -> Unit,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current

    var titolo by remember { mutableStateOf(bozzaIniziale?.titolo ?: "") }
    var descrizione by remember { mutableStateOf(bozzaIniziale?.descrizione ?: "") }
    var prezzo by remember { mutableStateOf(bozzaIniziale?.prezzo ?: "") }
    var categoriaSelezionata by remember {
        mutableStateOf(
            bozzaIniziale?.categoriaId?.ifBlank { null }
                ?: categorie.firstOrNull()?.id
                ?: ""
        )
    }
    var modalitaSelezionata by remember {
        mutableStateOf(bozzaIniziale?.modalitaConsegna ?: ModalitaConsegna.A_MANO)
    }
    var immagineBase64 by remember { mutableStateOf(bozzaIniziale?.immagineBase64 ?: "") }
    var anteprimaBitmap by remember {
        mutableStateOf(base64ToBitmap(bozzaIniziale?.immagineBase64))
    }
    var erroreLocale by remember { mutableStateOf<String?>(null) }

    var latitudine by remember { mutableStateOf<Double?>(null) }
    var longitudine by remember { mutableStateOf<Double?>(null) }
    var statoPosizione by remember { mutableStateOf<String?>(null) }

    val fusedLocationClient = remember(context) {
        LocationServices.getFusedLocationProviderClient(context)
    }

    @SuppressLint("MissingPermission")
    fun recuperaPosizione() {
        statoPosizione = "Ricerca posizione in corso..."
        fusedLocationClient
            .getCurrentLocation(
                Priority.PRIORITY_HIGH_ACCURACY,
                CancellationTokenSource().token
            )
            .addOnSuccessListener { location ->
                if (location != null) {
                    latitudine = location.latitude
                    longitudine = location.longitude
                    statoPosizione = "Posizione acquisita: %.4f, %.4f".format(location.latitude, location.longitude)
                } else {
                    statoPosizione = "Impossibile ottenere la posizione. Assicurati che il GPS sia attivo."
                }
            }
            .addOnFailureListener { e ->
                statoPosizione = "Errore durante il calcolo della posizione: ${e.message}"
            }
    }

    val permessoPosizioneLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestMultiplePermissions()
    ) { permessi ->
        val concesso = permessi[Manifest.permission.ACCESS_FINE_LOCATION] == true ||
                permessi[Manifest.permission.ACCESS_COARSE_LOCATION] == true
        if (concesso) {
            recuperaPosizione()
        } else {
            statoPosizione = "Permesso di localizzazione negato."
        }
    }

    // Salva automaticamente la bozza nel DataStore quando cambia un campo
    LaunchedEffect(titolo, descrizione, prezzo, categoriaSelezionata, modalitaSelezionata, immagineBase64) {
        onSalvaBozza(
            BozzaInserzione(
                titolo = titolo,
                descrizione = descrizione,
                prezzo = prezzo,
                categoriaId = categoriaSelezionata,
                modalitaConsegna = modalitaSelezionata,
                immagineBase64 = immagineBase64
            )
        )
    }

    // Se le categorie arrivano in ritardo dalla rete, seleziona automaticamente la prima
    LaunchedEffect(categorie) {
        if (categoriaSelezionata.isBlank() && categorie.isNotEmpty()) {
            categoriaSelezionata = categorie.first().id
        }
    }

    val selettoreFoto = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.PickVisualMedia()
    ) { uri: Uri? ->
        if (uri != null) {
            val risultato = uriToBitmapAndBase64(context, uri)
            if (risultato != null) {
                anteprimaBitmap = risultato.first
                immagineBase64 = risultato.second
                erroreLocale = null
            } else {
                erroreLocale = "Impossibile leggere l'immagine selezionata."
            }
        }
    }

    Column(
        modifier = modifier
            .fillMaxSize()
            .statusBarsPadding()
            .navigationBarsPadding()
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 8.dp, vertical = 4.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            IconButton(onClick = onTornaIndietro) {
                Icon(
                    imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                    contentDescription = "Torna indietro"
                )
            }
            Text(
                text = "Nuova inserzione",
                style = MaterialTheme.typography.titleLarge,
                fontWeight = FontWeight.Bold
            )
        }

        Column(
            modifier = Modifier
                .fillMaxSize()
                .verticalScroll(rememberScrollState())
                .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            Text(
                text = "Foto prodotto",
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.Bold
            )

            anteprimaBitmap?.let { bmp ->
                Image(
                    bitmap = bmp.asImageBitmap(),
                    contentDescription = "Anteprima prodotto",
                    contentScale = ContentScale.Crop,
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(180.dp)
                        .clip(RoundedCornerShape(12.dp))
                )
            }

            OutlinedButton(
                onClick = {
                    selettoreFoto.launch(
                        PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)
                    )
                },
                modifier = Modifier.fillMaxWidth()
            ) {
                Text(
                    text = if (immagineBase64.isBlank()) {
                        "Seleziona foto dalla galleria"
                    } else {
                        "Cambia foto"
                    }
                )
            }

            OutlinedTextField(
                value = titolo,
                onValueChange = { if (it.length <= 30) titolo = it },
                label = { Text("Titolo prodotto (${titolo.length}/30)") },
                placeholder = { Text("Es. Libro Algoritmi e Strutture Dati") },
                singleLine = true,
                modifier = Modifier.fillMaxWidth()
            )

            OutlinedTextField(
                value = descrizione,
                onValueChange = { if (it.length <= 1000) descrizione = it },
                label = { Text("Descrizione (${descrizione.length}/1000)") },
                placeholder = { Text("Descrivi condizioni e dettagli dell'articolo") },
                minLines = 3,
                modifier = Modifier.fillMaxWidth()
            )

            OutlinedTextField(
                value = prezzo,
                onValueChange = { prezzo = it },
                label = { Text("Prezzo (€)") },
                placeholder = { Text("Es. 25.00") },
                singleLine = true,
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                modifier = Modifier.fillMaxWidth()
            )

            if (categorie.isNotEmpty()) {
                Text(
                    text = "Categoria",
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold
                )
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    categorie.forEach { cat ->
                        FilterChip(
                            selected = categoriaSelezionata == cat.id,
                            onClick = { categoriaSelezionata = cat.id },
                            label = { Text(cat.name) }
                        )
                    }
                }
            }

            Text(
                text = "Modalità di consegna",
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.Bold
            )

            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .clickable { modalitaSelezionata = ModalitaConsegna.A_MANO },
                verticalAlignment = Alignment.CenterVertically
            ) {
                RadioButton(
                    selected = modalitaSelezionata == ModalitaConsegna.A_MANO,
                    onClick = { modalitaSelezionata = ModalitaConsegna.A_MANO }
                )
                Text(text = "Consegna a mano")
            }

            if (modalitaSelezionata == ModalitaConsegna.A_MANO) {
                OutlinedButton(
                    onClick = {
                        val haFine = ContextCompat.checkSelfPermission(
                            context,
                            Manifest.permission.ACCESS_FINE_LOCATION
                        ) == PackageManager.PERMISSION_GRANTED
                        val haCoarse = ContextCompat.checkSelfPermission(
                            context,
                            Manifest.permission.ACCESS_COARSE_LOCATION
                        ) == PackageManager.PERMISSION_GRANTED

                        if (haFine || haCoarse) {
                            recuperaPosizione()
                        } else {
                            permessoPosizioneLauncher.launch(
                                arrayOf(
                                    Manifest.permission.ACCESS_FINE_LOCATION,
                                    Manifest.permission.ACCESS_COARSE_LOCATION
                                )
                            )
                        }
                    },
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text(
                        text = if (latitudine != null && longitudine != null) {
                            "Aggiorna posizione di ritiro"
                        } else {
                            "Usa la mia posizione attuale"
                        }
                    )
                }

                statoPosizione?.let { msg ->
                    Text(
                        text = msg,
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }

            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .clickable { modalitaSelezionata = ModalitaConsegna.PER_POSTA },
                verticalAlignment = Alignment.CenterVertically
            ) {
                RadioButton(
                    selected = modalitaSelezionata == ModalitaConsegna.PER_POSTA,
                    onClick = { modalitaSelezionata = ModalitaConsegna.PER_POSTA }
                )
                Text(text = "Spedizione per posta")
            }

            val erroreDaMostrare = erroreLocale ?: messaggioErrore
            if (!erroreDaMostrare.isNullOrBlank()) {
                Text(
                    text = erroreDaMostrare,
                    color = MaterialTheme.colorScheme.error,
                    style = MaterialTheme.typography.bodyMedium
                )
            }

            Spacer(modifier = Modifier.weight(1f))

            Button(
                onClick = {
                    val prezzoNumerico = prezzo.replace(",", ".").toDoubleOrNull()
                    when {
                        immagineBase64.isBlank() -> erroreLocale = "Seleziona una foto per il prodotto."
                        titolo.isBlank() -> erroreLocale = "Inserisci il titolo del prodotto."
                        prezzoNumerico == null || prezzoNumerico <= 0.0 -> {
                            erroreLocale = "Inserisci un prezzo valido maggiore di 0."
                        }
                        categoriaSelezionata.isBlank() -> {
                            erroreLocale = "Seleziona una categoria."
                        }
                        modalitaSelezionata == ModalitaConsegna.A_MANO &&
                                (latitudine == null || longitudine == null) -> {
                            erroreLocale = "Acquisisci la posizione attuale per la consegna a mano."
                        }
                        else -> {
                            erroreLocale = null
                            onPubblica(
                                titolo.trim(),
                                descrizione.trim(),
                                prezzoNumerico,
                                categoriaSelezionata,
                                modalitaSelezionata,
                                immagineBase64,
                                if (modalitaSelezionata == ModalitaConsegna.A_MANO) latitudine else null,
                                if (modalitaSelezionata == ModalitaConsegna.A_MANO) longitudine else null
                            )
                        }
                    }
                },
                enabled = !isLoading,
                modifier = Modifier.fillMaxWidth()
            ) {
                if (isLoading) {
                    CircularProgressIndicator(modifier = Modifier.size(20.dp))
                } else {
                    Text(text = "Pubblica inserzione")
                }
            }
        }
    }
}

private fun base64ToBitmap(base64: String?): Bitmap? {
    if (base64.isNullOrBlank()) return null
    return runCatching {
        val pulito = base64.substringAfter("base64,", base64)
        val bytes = Base64.decode(pulito, Base64.DEFAULT)
        BitmapFactory.decodeByteArray(bytes, 0, bytes.size)
    }.getOrNull()
}

private fun uriToBitmapAndBase64(context: Context, uri: Uri): Pair<Bitmap, String>? {
    return runCatching {
        val bytesOriginali = context.contentResolver.openInputStream(uri)?.use { it.readBytes() }
            ?: return null
        val bitmapOriginale = BitmapFactory.decodeByteArray(bytesOriginali, 0, bytesOriginali.size)
            ?: return null

        val maxLato = 640
        val scala = minOf(
            maxLato.toFloat() / bitmapOriginale.width,
            maxLato.toFloat() / bitmapOriginale.height,
            1f
        )
        val larghezza = (bitmapOriginale.width * scala).toInt().coerceAtLeast(1)
        val altezza = (bitmapOriginale.height * scala).toInt().coerceAtLeast(1)
        var bitmapRidimensionata = Bitmap.createScaledBitmap(bitmapOriginale, larghezza, altezza, true)

        val maxBase64Length = 75_000
        var qualita = 75
        var base64: String

        while (true) {
            val outputStream = ByteArrayOutputStream()
            bitmapRidimensionata.compress(Bitmap.CompressFormat.JPEG, qualita, outputStream)
            base64 = Base64.encodeToString(outputStream.toByteArray(), Base64.NO_WRAP)

            if (base64.length <= maxBase64Length) break

            if (qualita > 30) {
                qualita -= 15
            } else {
                val nuovaLarghezza = (bitmapRidimensionata.width * 0.8f).toInt().coerceAtLeast(1)
                val nuovaAltezza = (bitmapRidimensionata.height * 0.8f).toInt().coerceAtLeast(1)
                bitmapRidimensionata = Bitmap.createScaledBitmap(
                    bitmapRidimensionata,
                    nuovaLarghezza,
                    nuovaAltezza,
                    true
                )
            }
        }

        bitmapRidimensionata to base64
    }.getOrNull()
}