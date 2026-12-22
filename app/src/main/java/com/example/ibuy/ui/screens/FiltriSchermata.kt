package com.example.ibuy.ui.screens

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
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material3.Button
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.RadioButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.ibuy.data.model.ModalitaConsegna
import com.example.ibuy.data.remote.CategoryEntryDto
import com.example.ibuy.ui.viewmodel.FiltriVetrina

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun FiltriSchermata(
    filtriAttuali: FiltriVetrina,
    categorie: List<CategoryEntryDto>,
    onApplicaFiltri: (FiltriVetrina) -> Unit,
    onTornaIndietro: () -> Unit,
    modifier: Modifier = Modifier
) {
    var testo by remember { mutableStateOf(filtriAttuali.testo) }
    var categoria by remember { mutableStateOf(filtriAttuali.categoria) }
    var modalita by remember { mutableStateOf(filtriAttuali.modalitaConsegna) }
    var distanzaKm by remember { mutableStateOf(filtriAttuali.distanzaMaxKm) }

    val soglieDistanza = listOf(1.0, 5.0, 10.0, 25.0, 50.0)

    Column(
        modifier = modifier
            .fillMaxSize()
            .statusBarsPadding()
            .navigationBarsPadding()
    ) {
        // Barra superiore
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
                text = "Filtri",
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
            // 1. Testo libero
            OutlinedTextField(
                value = testo,
                onValueChange = { testo = it },
                label = { Text("Cerca per titolo o descrizione") },
                singleLine = true,
                modifier = Modifier.fillMaxWidth()
            )

            // 2. Categoria singola
            Text(
                text = "Categoria",
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.Bold
            )
            FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                FilterChip(
                    selected = categoria == null,
                    onClick = { categoria = null },
                    label = { Text("Tutte") }
                )
                categorie.forEach { cat ->
                    FilterChip(
                        selected = categoria == cat.id,
                        onClick = { categoria = cat.id },
                        label = { Text(cat.name) }
                    )
                }
            }

            // 3. Modalità di consegna
            Text(
                text = "Modalità di consegna",
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.Bold
            )
            RigaOpzione("Tutte", modalita == null) {
                modalita = null
            }
            RigaOpzione("Consegna a mano", modalita == ModalitaConsegna.A_MANO) {
                modalita = ModalitaConsegna.A_MANO
            }
            RigaOpzione("Spedizione per posta", modalita == ModalitaConsegna.PER_POSTA) {
                modalita = ModalitaConsegna.PER_POSTA
                distanzaKm = null
            }

            // 4. Distanza massima (soglie predefinite per consegna a mano)
            if (modalita != ModalitaConsegna.PER_POSTA) {
                Text(
                    text = "Distanza massima",
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold
                )
                FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    FilterChip(
                        selected = distanzaKm == null,
                        onClick = { distanzaKm = null },
                        label = { Text("Qualsiasi") }
                    )
                    soglieDistanza.forEach { km ->
                        FilterChip(
                            selected = distanzaKm == km,
                            onClick = { distanzaKm = km },
                            label = { Text("${km.toInt()} km") }
                        )
                    }
                }
            }

            Spacer(modifier = Modifier.height(8.dp))

            // Bottoni finali
            OutlinedButton(
                onClick = {
                    testo = ""
                    categoria = null
                    modalita = null
                    distanzaKm = null
                    onApplicaFiltri(FiltriVetrina())
                    onTornaIndietro()
                },
                modifier = Modifier.fillMaxWidth()
            ) {
                Text("Azzera filtri")
            }

            Button(
                onClick = {
                    onApplicaFiltri(
                        filtriAttuali.copy(
                            testo = testo.trim(),
                            categoria = categoria,
                            modalitaConsegna = modalita,
                            distanzaMaxKm = distanzaKm
                        )
                    )
                    onTornaIndietro()
                },
                modifier = Modifier.fillMaxWidth()
            ) {
                Text("Applica filtri")
            }
        }
    }
}

@Composable
private fun RigaOpzione(
    etichetta: String,
    selezionata: Boolean,
    onClick: () -> Unit
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clickable { onClick() },
        verticalAlignment = Alignment.CenterVertically
    ) {
        RadioButton(selected = selezionata, onClick = onClick)
        Text(text = etichetta)
    }
}