package com.example.ibuy.ui.screens

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Person
import androidx.compose.material.icons.filled.Search
import androidx.compose.material3.FloatingActionButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.ibuy.data.model.Annuncio
import com.example.ibuy.ui.components.AnnuncioCard

@Composable
fun VetrinaSchermata(
    prodotti: List<Annuncio>,
    onSelezionaProdotto: (Int) -> Unit,
    onApriFiltri: () -> Unit,
    onApriProfilo: () -> Unit,
    onCreaInserzione: () -> Unit,
    onCaricaAltri: () -> Unit = {},
    modifier: Modifier = Modifier
) {
    val listState = rememberLazyListState()

    // Rileva quando l'utente scorre vicino alla fine della lista
    val vicinoAllaFine by remember(prodotti.size) {
        derivedStateOf {
            val ultimoVisibile = listState.layoutInfo.visibleItemsInfo.lastOrNull()?.index ?: 0
            prodotti.isNotEmpty() && ultimoVisibile >= prodotti.size - 3
        }
    }

    LaunchedEffect(vicinoAllaFine) {
        if (vicinoAllaFine) {
            onCaricaAltri()
        }
    }

    Box(
        modifier = modifier
            .fillMaxSize()
            .statusBarsPadding()
    ) {
        Column(modifier = Modifier.fillMaxSize()) {
            // Barra superiore
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp, vertical = 8.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = "iBuy - Vetrina",
                    style = MaterialTheme.typography.titleLarge,
                    fontWeight = FontWeight.Bold
                )
                Row {
                    IconButton(onClick = onApriFiltri) {
                        Icon(
                            imageVector = Icons.Default.Search,
                            contentDescription = "Filtri"
                        )
                    }
                    IconButton(onClick = onApriProfilo) {
                        Icon(
                            imageVector = Icons.Default.Person,
                            contentDescription = "Profilo"
                        )
                    }
                }
            }

            // Lista prodotti
            LazyColumn(
                state = listState,
                modifier = Modifier.fillMaxSize(),
                contentPadding = PaddingValues(
                    start = 16.dp,
                    end = 16.dp,
                    top = 8.dp,
                    bottom = 88.dp
                ),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                items(prodotti, key = { it.id }) { prodotto ->
                    AnnuncioCard(
                        prodotto = prodotto,
                        onClick = { onSelezionaProdotto(prodotto.id) }
                    )
                }
            }
        }

        // Bottone + in basso a destra
        FloatingActionButton(
            onClick = onCreaInserzione,
            modifier = Modifier
                .align(Alignment.BottomEnd)
                .navigationBarsPadding()
                .padding(16.dp)
        ) {
            Icon(
                imageVector = Icons.Default.Add,
                contentDescription = "Crea inserzione"
            )
        }
    }
}