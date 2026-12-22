package com.example.ibuy.ui.screens

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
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
import androidx.compose.material3.Card
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.unit.dp
import com.example.ibuy.data.model.CartaCreditoSalvata

@Composable
fun CartaCreditoSchermata(
    cartaAttuale: CartaCreditoSalvata,
    isLoading: Boolean,
    messaggioErrore: String?,
    onSalvaCarta: (intestatario: String, numero: String, mese: Int, anno: Int, cvv: String) -> Unit,
    onTornaIndietro: () -> Unit,
    modifier: Modifier = Modifier
) {
    // 1. Stati locali dei campi di testo
    var intestatario by remember(cartaAttuale.intestatario) {
        mutableStateOf(cartaAttuale.intestatario)
    }
    var numeroCarta by remember { mutableStateOf("") }
    var meseScadenza by remember(cartaAttuale.meseScadenza) {
        mutableStateOf(if (cartaAttuale.meseScadenza > 0) cartaAttuale.meseScadenza.toString() else "")
    }
    var annoScadenza by remember(cartaAttuale.annoScadenza) {
        mutableStateOf(if (cartaAttuale.annoScadenza > 0) cartaAttuale.annoScadenza.toString() else "")
    }
    var cvv by remember { mutableStateOf("") }
    var erroreLocale by remember { mutableStateOf<String?>(null) }

    // 2. Contenitore principale a tutta altezza con margini per barra di stato e navigazione
    Column(
        modifier = modifier
            .fillMaxSize()
            .statusBarsPadding()
            .navigationBarsPadding()
    ) {
        // 3. Barra superiore con freccia indietro e titolo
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
                text = "Carta di credito",
                style = MaterialTheme.typography.titleLarge,
                fontWeight = FontWeight.Bold
            )
        }

        // 4. Corpo scorrevole della schermata
        Column(
            modifier = Modifier
                .fillMaxSize()
                .verticalScroll(rememberScrollState())
                .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            // 5. Riepilogo carta già salvata (se presente)
            if (cartaAttuale.isPresente) {
                Card(modifier = Modifier.fillMaxWidth()) {
                    Column(modifier = Modifier.padding(16.dp)) {
                        Text(
                            text = "Carta attualmente salvata",
                            style = MaterialTheme.typography.labelLarge,
                            fontWeight = FontWeight.Bold
                        )
                        Text(
                            text = "•••• ${cartaAttuale.ultimeQuattroCifre} (${cartaAttuale.intestatario})",
                            style = MaterialTheme.typography.bodyMedium
                        )
                        Text(
                            text = "Scadenza: ${cartaAttuale.meseScadenza}/${cartaAttuale.annoScadenza}",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
            }

            Text(
                text = "Il CVV viene verificato dal server e non viene salvato sul dispositivo.",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )

            // 6. Campi di input
            OutlinedTextField(
                value = intestatario,
                onValueChange = { intestatario = it },
                label = { Text("Intestatario carta") },
                placeholder = { Text("Es. Mario Rossi") },
                singleLine = true,
                modifier = Modifier.fillMaxWidth()
            )

            OutlinedTextField(
                value = numeroCarta,
                onValueChange = { numeroCarta = it.filter { c -> c.isDigit() }.take(4) },
                label = { Text("Numero carta (4 cifre)") },
                placeholder = { Text("Es. 0357") },
                singleLine = true,
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                modifier = Modifier.fillMaxWidth()
            )

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                OutlinedTextField(
                    value = meseScadenza,
                    onValueChange = { meseScadenza = it.filter { c -> c.isDigit() }.take(2) },
                    label = { Text("Mese (1-12)") },
                    placeholder = { Text("06") },
                    singleLine = true,
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                    modifier = Modifier.weight(1f)
                )

                OutlinedTextField(
                    value = annoScadenza,
                    onValueChange = { annoScadenza = it.filter { c -> c.isDigit() }.take(4) },
                    label = { Text("Anno") },
                    placeholder = { Text("2030") },
                    singleLine = true,
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                    modifier = Modifier.weight(1f)
                )
            }

            OutlinedTextField(
                value = cvv,
                onValueChange = { cvv = it.filter { c -> c.isDigit() }.take(3) },
                label = { Text("Codice di sicurezza (CVV - 3 cifre)") },
                placeholder = { Text("Es. 047") },
                singleLine = true,
                visualTransformation = PasswordVisualTransformation(),
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.NumberPassword),
                modifier = Modifier.fillMaxWidth()
            )

            // 7. Eventuale messaggio di errore (locale o arrivato dal server)
            val testoErrore = erroreLocale ?: messaggioErrore
            if (!testoErrore.isNullOrBlank()) {
                Text(
                    text = testoErrore,
                    color = MaterialTheme.colorScheme.error,
                    style = MaterialTheme.typography.bodySmall
                )
            }

            Spacer(modifier = Modifier.weight(1f))

            // 8. Bottone di conferma e salvataggio
            Button(
                onClick = {
                    val mese = meseScadenza.toIntOrNull()
                    val anno = annoScadenza.toIntOrNull()
                    if (
                        intestatario.isBlank() ||
                        numeroCarta.length != 4 ||
                        mese == null || mese !in 1..12 ||
                        anno == null || anno < 2026 ||
                        cvv.length != 3
                    ) {
                        erroreLocale = "Inserisci intestatario, 4 cifre della carta, scadenza valida e CVV di 3 cifre."
                    } else {
                        erroreLocale = null
                        onSalvaCarta(intestatario, numeroCarta, mese, anno, cvv)
                    }
                },
                enabled = !isLoading,
                shape = RoundedCornerShape(8.dp),
                modifier = Modifier.fillMaxWidth()
            ) {
                if (isLoading) {
                    CircularProgressIndicator(
                        modifier = Modifier.size(20.dp),
                        strokeWidth = 2.dp
                    )
                } else {
                    Text(text = "Salva carta di credito")
                }
            }
        }
    }
}