package com.example.ibuy.ui.screens

import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.net.Uri
import android.util.Base64
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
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
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Person
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.Checkbox
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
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
import com.example.ibuy.data.model.CartaCreditoSalvata
import com.example.ibuy.data.model.IndirizzoSpedizione
import com.example.ibuy.data.model.ProfiloUtente
import java.io.ByteArrayOutputStream

@Composable
fun ProfiloSchermata(
    profilo: ProfiloUtente = ProfiloUtente(),
    cartaSalvata: CartaCreditoSalvata = profilo.cartaCredito,
    testoTerminiCompratore: String? = null,
    testoTerminiVenditore: String? = null,
    onSalvaDatiBase: (nome: String, cognome: String, telefono: String, iban: String) -> Unit = { _, _, _, _ -> },
    onSalvaFotoProfilo: (immagineBase64: String) -> Unit = {},
    onSalvaIndirizzo: (IndirizzoSpedizione) -> Unit = {},
    onAggiornaTerminiCompratore: (Boolean) -> Unit = {},
    onAggiornaTerminiVenditore: (Boolean) -> Unit = {},
    onVisualizzaTerminiCompratore: () -> Unit = {},
    onVisualizzaTerminiVenditore: () -> Unit = {},
    onApriCartaCredito: () -> Unit = {},
    onTornaIndietro: () -> Unit,
    onApriStorico: () -> Unit = {},
    onApriMieiAnnunci: () -> Unit = {},
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current

    var nome by remember { mutableStateOf(profilo.nome) }
    var cognome by remember { mutableStateOf(profilo.cognome) }
    var telefono by remember { mutableStateOf(profilo.telefono) }
    var iban by remember { mutableStateOf(profilo.iban) }

    var via by remember { mutableStateOf(profilo.indirizzoSpedizione.via) }
    var cap by remember { mutableStateOf(profilo.indirizzoSpedizione.cap) }
    var citta by remember { mutableStateOf(profilo.indirizzoSpedizione.citta) }
    var provincia by remember { mutableStateOf(profilo.indirizzoSpedizione.provincia) }
    var stato by remember { mutableStateOf(profilo.indirizzoSpedizione.stato) }

    var erroreIban by remember { mutableStateOf<String?>(null) }
    var erroreIndirizzo by remember { mutableStateOf<String?>(null) }

    // Stato per il dialog delle condizioni d'uso: titolo + quale tipo è aperto
    var tipoTerminiAperto by remember { mutableStateOf<String?>(null) }

    val fotoBitmap = remember(profilo.immagineProfiloBase64) {
        decodeProfiloBase64(profilo.immagineProfiloBase64)
    }

    val selettoreFoto = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.PickVisualMedia()
    ) { uri: Uri? ->
        if (uri != null) {
            uriToProfiloBase64(context, uri)?.let { base64 ->
                onSalvaFotoProfilo(base64)
            }
        }
    }

    LaunchedEffect(profilo) {
        if (nome.isBlank() && profilo.nome.isNotBlank()) nome = profilo.nome
        if (cognome.isBlank() && profilo.cognome.isNotBlank()) cognome = profilo.cognome
        if (telefono.isBlank() && profilo.telefono.isNotBlank()) telefono = profilo.telefono
        if (iban.isBlank() && profilo.iban.isNotBlank()) iban = profilo.iban
        if (via.isBlank() && profilo.indirizzoSpedizione.via.isNotBlank()) via = profilo.indirizzoSpedizione.via
        if (cap.isBlank() && profilo.indirizzoSpedizione.cap.isNotBlank()) cap = profilo.indirizzoSpedizione.cap
        if (citta.isBlank() && profilo.indirizzoSpedizione.citta.isNotBlank()) citta = profilo.indirizzoSpedizione.citta
        if (provincia.isBlank() && profilo.indirizzoSpedizione.provincia.isNotBlank()) provincia = profilo.indirizzoSpedizione.provincia
        if (stato.isBlank() && profilo.indirizzoSpedizione.stato.isNotBlank()) stato = profilo.indirizzoSpedizione.stato
    }

    Column(
        modifier = modifier
            .fillMaxSize()
            .statusBarsPadding()
            .navigationBarsPadding()
    ) {
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 8.dp, vertical = 4.dp)
        ) {
            IconButton(
                onClick = onTornaIndietro,
                modifier = Modifier.align(Alignment.CenterStart)
            ) {
                Icon(
                    imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                    contentDescription = "Torna indietro"
                )
            }
            Text(
                text = "Profilo",
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.Bold,
                modifier = Modifier.align(Alignment.Center)
            )
        }

        Column(
            modifier = Modifier
                .fillMaxSize()
                .verticalScroll(rememberScrollState())
                .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Text(
                text = "Completa il profilo",
                style = MaterialTheme.typography.headlineMedium,
                fontWeight = FontWeight.Bold
            )

            // Foto profilo
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(16.dp)
            ) {
                Box(
                    modifier = Modifier
                        .size(64.dp)
                        .clip(CircleShape)
                        .background(MaterialTheme.colorScheme.surfaceVariant)
                        .clickable {
                            selettoreFoto.launch(
                                PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)
                            )
                        },
                    contentAlignment = Alignment.Center
                ) {
                    if (fotoBitmap != null) {
                        Image(
                            bitmap = fotoBitmap.asImageBitmap(),
                            contentDescription = "Foto profilo",
                            contentScale = ContentScale.Crop,
                            modifier = Modifier.fillMaxSize()
                        )
                    } else {
                        Icon(
                            imageVector = Icons.Default.Person,
                            contentDescription = "Foto profilo",
                            tint = MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.size(32.dp)
                        )
                    }
                }
                TextButton(
                    onClick = {
                        selettoreFoto.launch(
                            PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)
                        )
                    }
                ) {
                    Text(if (fotoBitmap == null) "Carica foto profilo" else "Cambia foto profilo")
                }
            }

            OutlinedTextField(
                value = nome,
                onValueChange = { if (it.length <= 15) nome = it },
                label = { Text("Nome (max 15)") },
                singleLine = true,
                modifier = Modifier.fillMaxWidth()
            )

            OutlinedTextField(
                value = cognome,
                onValueChange = { if (it.length <= 15) cognome = it },
                label = { Text("Cognome (max 15)") },
                singleLine = true,
                modifier = Modifier.fillMaxWidth()
            )

            OutlinedTextField(
                value = telefono,
                onValueChange = { telefono = it.filter { c -> c.isDigit() || c == '+' } },
                label = { Text("Numero di cellulare") },
                singleLine = true,
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Phone),
                modifier = Modifier.fillMaxWidth()
            )

            Spacer(modifier = Modifier.height(4.dp))
            Text(
                text = "Dati venditore",
                style = MaterialTheme.typography.titleLarge,
                fontWeight = FontWeight.Bold
            )

            OutlinedTextField(
                value = iban,
                onValueChange = { iban = it.uppercase().take(10) },
                label = { Text("IBAN (10 caratteri: es. IT60X05428)") },
                singleLine = true,
                isError = erroreIban != null,
                supportingText = erroreIban?.let { msg -> { Text(msg) } },
                modifier = Modifier.fillMaxWidth()
            )

            Button(
                onClick = {
                    val ibanRegex = Regex("^[A-Z]{2}[0-9]{2}[A-Z][0-9]{5}$")
                    if (iban.isNotBlank() && !ibanRegex.matches(iban)) {
                        erroreIban = "Formato non valido: 2 lettere, 2 cifre, 1 lettera, 5 cifre."
                    } else {
                        erroreIban = null
                        onSalvaDatiBase(nome.trim(), cognome.trim(), telefono.trim(), iban.trim())
                    }
                },
                shape = RoundedCornerShape(8.dp),
                modifier = Modifier.align(Alignment.End)
            ) {
                Text(text = "Salva dati")
            }

            Spacer(modifier = Modifier.height(8.dp))
            Text(
                text = "Dati compratore",
                style = MaterialTheme.typography.titleLarge,
                fontWeight = FontWeight.Bold
            )

            Button(
                onClick = onApriCartaCredito,
                shape = RoundedCornerShape(8.dp),
                modifier = Modifier.fillMaxWidth()
            ) {
                Text(
                    text = if (cartaSalvata.isPresente) {
                        "Carta salvata: •••• ${cartaSalvata.ultimeQuattroCifre}"
                    } else {
                        "Aggiungi carta di credito"
                    }
                )
            }

            Text(
                text = "Indirizzo di spedizione",
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.SemiBold
            )

            OutlinedTextField(
                value = via,
                onValueChange = { via = it },
                label = { Text("Via") },
                singleLine = true,
                modifier = Modifier.fillMaxWidth()
            )

            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                OutlinedTextField(
                    value = cap,
                    onValueChange = { cap = it.filter { c -> c.isDigit() }.take(5) },
                    label = { Text("CAP") },
                    singleLine = true,
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                    modifier = Modifier.weight(1f)
                )
                OutlinedTextField(
                    value = citta,
                    onValueChange = { citta = it },
                    label = { Text("Città") },
                    singleLine = true,
                    modifier = Modifier.weight(2f)
                )
            }

            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                OutlinedTextField(
                    value = provincia,
                    onValueChange = { provincia = it },
                    label = { Text("Provincia") },
                    singleLine = true,
                    modifier = Modifier.weight(1f)
                )
                OutlinedTextField(
                    value = stato,
                    onValueChange = { stato = it },
                    label = { Text("Stato") },
                    singleLine = true,
                    modifier = Modifier.weight(1f)
                )
            }

            if (erroreIndirizzo != null) {
                Text(
                    text = erroreIndirizzo!!,
                    color = MaterialTheme.colorScheme.error,
                    style = MaterialTheme.typography.bodySmall
                )
            }

            Button(
                onClick = {
                    val ind = IndirizzoSpedizione(
                        via = via.trim(),
                        cap = cap.trim(),
                        citta = citta.trim(),
                        provincia = provincia.trim(),
                        stato = stato.trim()
                    )
                    if (!ind.isCompleto) {
                        erroreIndirizzo = "Compila tutti i campi dell'indirizzo di spedizione."
                    } else {
                        erroreIndirizzo = null
                        onSalvaIndirizzo(ind)
                    }
                },
                shape = RoundedCornerShape(8.dp),
                modifier = Modifier.align(Alignment.End)
            ) {
                Text(text = "Salva indirizzo")
            }

            Spacer(modifier = Modifier.height(8.dp))
            Text(
                text = "Condizioni d'uso",
                style = MaterialTheme.typography.titleLarge,
                fontWeight = FontWeight.Bold
            )

            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Checkbox(
                    checked = profilo.condizioniCompratoreAccettate,
                    onCheckedChange = onAggiornaTerminiCompratore
                )
                Text(
                    text = "Accetto le condizioni del compratore",
                    modifier = Modifier.weight(1f)
                )
                TextButton(
                    onClick = {
                        onVisualizzaTerminiCompratore()
                        tipoTerminiAperto = "compratore"
                    }
                ) {
                    Text("Leggi")
                }
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Checkbox(
                    checked = profilo.condizioniVenditoreAccettate,
                    onCheckedChange = onAggiornaTerminiVenditore
                )
                Text(
                    text = "Accetto le condizioni del venditore",
                    modifier = Modifier.weight(1f)
                )
                TextButton(
                    onClick = {
                        onVisualizzaTerminiVenditore()
                        tipoTerminiAperto = "venditore"
                    }
                ) {
                    Text("Leggi")
                }
            }

            Spacer(modifier = Modifier.height(4.dp))

            Button(
                onClick = onApriStorico,
                shape = RoundedCornerShape(8.dp),
                modifier = Modifier.fillMaxWidth()
            ) {
                Text(text = "Storico vendite")
            }

            Button(
                onClick = onApriMieiAnnunci,
                shape = RoundedCornerShape(8.dp),
                modifier = Modifier.fillMaxWidth()
            ) {
                Text(text = "I miei annunci")
            }
        }
    }

    // Dialog per mostrare il testo delle condizioni d'uso
    if (tipoTerminiAperto != null) {
        val isCompratore = tipoTerminiAperto == "compratore"
        val titolo = if (isCompratore) "Condizioni del compratore" else "Condizioni del venditore"
        val testo = if (isCompratore) testoTerminiCompratore else testoTerminiVenditore

        AlertDialog(
            onDismissRequest = { tipoTerminiAperto = null },
            title = { Text(text = titolo, fontWeight = FontWeight.Bold) },
            text = {
                Text(
                    text = testo?.ifBlank { "Testo non disponibile al momento." }
                        ?: "Caricamento condizioni d'uso...",
                    modifier = Modifier.verticalScroll(rememberScrollState())
                )
            },
            confirmButton = {
                TextButton(onClick = { tipoTerminiAperto = null }) {
                    Text("Chiudi")
                }
            }
        )
    }
}

private fun decodeProfiloBase64(base64: String): Bitmap? {
    if (base64.isBlank()) return null
    return runCatching {
        val clean = base64.substringAfter(",", base64)
        val bytes = Base64.decode(clean, Base64.DEFAULT)
        BitmapFactory.decodeByteArray(bytes, 0, bytes.size)
    }.getOrNull()
}

private fun uriToProfiloBase64(context: Context, uri: Uri): String? {
    return runCatching {
        val bytesOriginali = context.contentResolver.openInputStream(uri)?.use { it.readBytes() }
            ?: return null
        val bitmapOriginale = BitmapFactory.decodeByteArray(bytesOriginali, 0, bytesOriginali.size)
            ?: return null

        val maxLato = 512
        val scala = minOf(
            maxLato.toFloat() / bitmapOriginale.width,
            maxLato.toFloat() / bitmapOriginale.height,
            1f
        )
        val larghezza = (bitmapOriginale.width * scala).toInt().coerceAtLeast(1)
        val altezza = (bitmapOriginale.height * scala).toInt().coerceAtLeast(1)
        val bitmapRidimensionata = Bitmap.createScaledBitmap(bitmapOriginale, larghezza, altezza, true)

        val outputStream = ByteArrayOutputStream()
        bitmapRidimensionata.compress(Bitmap.CompressFormat.JPEG, 75, outputStream)
        Base64.encodeToString(outputStream.toByteArray(), Base64.NO_WRAP)
    }.getOrNull()
}