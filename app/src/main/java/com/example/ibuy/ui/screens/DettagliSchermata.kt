package com.example.ibuy.ui.screens

import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.util.Base64
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Person
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.ibuy.data.model.Annuncio
import com.example.ibuy.data.model.ModalitaConsegna
import com.example.ibuy.data.model.ProfiloUtente
import com.example.ibuy.data.remote.PublicUserDto
import com.mapbox.geojson.Point
import com.mapbox.maps.extension.compose.MapboxMap
import com.mapbox.maps.extension.compose.animation.viewport.rememberMapViewportState
import com.mapbox.maps.extension.compose.annotation.ViewAnnotation
import com.mapbox.maps.viewannotation.geometry
import com.mapbox.maps.viewannotation.viewAnnotationOptions

@Composable
fun DettagliSchermata(
    prodotto: Annuncio?,
    venditore: PublicUserDto?,
    profiloAcquirente: ProfiloUtente,
    mioUserId: Int,
    onTornaIndietro: () -> Unit,
    onAcquista: (Int) -> Unit = {},
    isAcquistoLoading: Boolean = false,
    erroreAcquisto: String? = null,
    modifier: Modifier = Modifier
) {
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
                text = "Dettaglio prodotto",
                style = MaterialTheme.typography.titleLarge,
                fontWeight = FontWeight.Bold
            )
        }

        if (prodotto == null) {
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(16.dp),
                verticalArrangement = Arrangement.Center,
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                Text(text = "Prodotto non trovato")
            }
        } else {
            val isMioAnnuncio = mioUserId != 0 && prodotto.sellerId == mioUserId
            val bitmapProdotto = remember(prodotto.image) { decodeBase64Bitmap(prodotto.image) }
            val bitmapVenditore = remember(venditore?.profilePicture) {
                decodeBase64Bitmap(venditore?.profilePicture)
            }

            val mancaIndirizzoPerPosta =
                prodotto.deliveryMethod == ModalitaConsegna.PER_POSTA &&
                        !profiloAcquirente.indirizzoSpedizione.isCompleto

            val motivoBloccoAcquisto = when {
                isMioAnnuncio -> "È un tuo annuncio"
                !profiloAcquirente.isProntoPerComprare ->
                    "Completa nome, cognome, carta di credito e accetta le condizioni d'uso del compratore nel profilo."
                mancaIndirizzoPerPosta ->
                    "Per la consegna per posta devi salvare un indirizzo di spedizione completo nel profilo."
                else -> null
            }

            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .verticalScroll(rememberScrollState())
                    .padding(16.dp),
                verticalArrangement = Arrangement.spacedBy(16.dp)
            ) {
                bitmapProdotto?.let { bmp ->
                    Card(modifier = Modifier.fillMaxWidth()) {
                        Image(
                            bitmap = bmp.asImageBitmap(),
                            contentDescription = "Immagine prodotto",
                            contentScale = ContentScale.Fit,
                            modifier = Modifier
                                .fillMaxWidth()
                                .heightIn(min = 180.dp, max = 340.dp)
                                .padding(8.dp)
                        )
                    }
                }

                Card(modifier = Modifier.fillMaxWidth()) {
                    Column(modifier = Modifier.padding(16.dp)) {
                        Text(
                            text = prodotto.title,
                            style = MaterialTheme.typography.headlineSmall,
                            fontWeight = FontWeight.Bold
                        )
                        Spacer(modifier = Modifier.height(8.dp))
                        Text(
                            text = "€ %.2f".format(prodotto.price),
                            style = MaterialTheme.typography.titleLarge,
                            color = MaterialTheme.colorScheme.primary,
                            fontWeight = FontWeight.Bold
                        )
                        Spacer(modifier = Modifier.height(8.dp))
                        Text(
                            text = if (prodotto.deliveryMethod == ModalitaConsegna.A_MANO) {
                                "Consegna: A mano"
                            } else {
                                "Consegna: Spedizione per posta"
                            },
                            style = MaterialTheme.typography.bodyMedium
                        )
                    }
                }

                Card(modifier = Modifier.fillMaxWidth()) {
                    Column(modifier = Modifier.padding(16.dp)) {
                        Text(
                            text = "Descrizione",
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.Bold
                        )
                        Spacer(modifier = Modifier.height(8.dp))
                        Text(
                            text = prodotto.description.ifBlank { "Nessuna descrizione disponibile." },
                            style = MaterialTheme.typography.bodyMedium
                        )
                    }
                }

                Card(modifier = Modifier.fillMaxWidth()) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(16.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        if (bitmapVenditore != null) {
                            Image(
                                bitmap = bitmapVenditore.asImageBitmap(),
                                contentDescription = "Foto venditore",
                                contentScale = ContentScale.Crop,
                                modifier = Modifier
                                    .size(48.dp)
                                    .clip(CircleShape)
                            )
                        } else {
                            Box(
                                modifier = Modifier
                                    .size(48.dp)
                                    .clip(CircleShape)
                                    .background(MaterialTheme.colorScheme.surfaceVariant),
                                contentAlignment = Alignment.Center
                            ) {
                                Icon(
                                    imageVector = Icons.Default.Person,
                                    contentDescription = "Foto venditore"
                                )
                            }
                        }

                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = "Venditore",
                                style = MaterialTheme.typography.labelLarge,
                                fontWeight = FontWeight.Bold
                            )
                            val nomeCompleto = listOfNotNull(
                                venditore?.firstName?.takeIf { it.isNotBlank() },
                                venditore?.lastName?.takeIf { it.isNotBlank() }
                            ).joinToString(" ")
                            Text(
                                text = when {
                                    isMioAnnuncio && nomeCompleto.isNotBlank() -> "$nomeCompleto (Tu)"
                                    isMioAnnuncio -> "Tu (Venditore #${prodotto.sellerId})"
                                    nomeCompleto.isNotBlank() -> nomeCompleto
                                    else -> "Venditore #${prodotto.sellerId}"
                                },
                                style = MaterialTheme.typography.bodyLarge
                            )
                        }
                    }
                }

                if (prodotto.deliveryMethod == ModalitaConsegna.A_MANO) {
                    val lat = prodotto.latitude
                    val lon = prodotto.longitude
                    Card(modifier = Modifier.fillMaxWidth()) {
                        Column(
                            modifier = Modifier.padding(16.dp),
                            verticalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Text(
                                text = "Posizione di consegna",
                                style = MaterialTheme.typography.titleMedium,
                                fontWeight = FontWeight.Bold
                            )
                            if (lat != null && lon != null) {
                                val punto = Point.fromLngLat(lon, lat)
                                val viewportState = rememberMapViewportState {
                                    setCameraOptions {
                                        center(punto)
                                        zoom(14.0)
                                    }
                                }
                                Box(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .height(220.dp)
                                        .clip(RoundedCornerShape(12.dp))
                                ) {
                                    MapboxMap(
                                        modifier = Modifier.fillMaxSize(),
                                        mapViewportState = viewportState
                                    ) {
                                        ViewAnnotation(
                                            options = viewAnnotationOptions {
                                                geometry(punto)
                                                allowOverlap(true)
                                            }
                                        ) {
                                            Box(
                                                modifier = Modifier
                                                    .size(18.dp)
                                                    .clip(CircleShape)
                                                    .background(MaterialTheme.colorScheme.error)
                                            )
                                        }
                                    }
                                }
                            } else {
                                Text(
                                    text = "Coordinate di ritiro non disponibili.",
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                        }
                    }
                }

                if (motivoBloccoAcquisto != null && !isMioAnnuncio) {
                    Text(
                        text = motivoBloccoAcquisto,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        style = MaterialTheme.typography.bodySmall
                    )
                }

                if (erroreAcquisto != null) {
                    Text(
                        text = erroreAcquisto,
                        color = MaterialTheme.colorScheme.error,
                        style = MaterialTheme.typography.bodyMedium
                    )
                }

                Spacer(modifier = Modifier.height(8.dp))

                Button(
                    onClick = { onAcquista(prodotto.id) },
                    enabled = motivoBloccoAcquisto == null && !isAcquistoLoading,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    if (isAcquistoLoading) {
                        CircularProgressIndicator(
                            modifier = Modifier.size(20.dp),
                            strokeWidth = 2.dp
                        )
                    } else {
                        Text(
                            text = if (isMioAnnuncio) {
                                "È un tuo annuncio"
                            } else {
                                "Acquista prodotto"
                            }
                        )
                    }
                }
            }
        }
    }
}

private fun decodeBase64Bitmap(base64: String?): Bitmap? {
    if (base64.isNullOrBlank()) return null
    return runCatching {
        val clean = base64.substringAfter(",", base64)
        val bytes = Base64.decode(clean, Base64.DEFAULT)
        BitmapFactory.decodeByteArray(bytes, 0, bytes.size)
    }.getOrNull()
}