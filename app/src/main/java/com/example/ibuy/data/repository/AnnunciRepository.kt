package com.example.ibuy.data.repository

import com.example.ibuy.data.local.AnnuncioDao
import com.example.ibuy.data.local.toEntity
import com.example.ibuy.data.model.Annuncio
import com.example.ibuy.data.model.ModalitaConsegna
import com.example.ibuy.data.remote.CategoryEntryDto
import com.example.ibuy.data.remote.DeliveryDto
import com.example.ibuy.data.remote.IBuyRemoteDataSource
import com.example.ibuy.data.remote.ListingInputDto
import com.example.ibuy.data.remote.PickupLocationDto
import com.example.ibuy.data.remote.PublicUserDto
import com.example.ibuy.data.remote.PurchaseConfirmationDto

data class PaginaAnnunci(
    val annunci: List<Annuncio>,
    val nextBeforeCreatedAt: String?
)

class AnnunciRepository(
    private val remote: IBuyRemoteDataSource,
    private val annuncioDao: AnnuncioDao,
    private val profiloRepo: ProfiloRepository
) {
    suspend fun caricaAnnunciVetrina(
        beforeCreatedAt: String? = null,
        category: String? = null,
        text: String? = null,
        deliveryMethod: String? = null,
        maxDistanceKm: Double? = null,
        latitude: Double? = null,
        longitude: Double? = null,
        usaCacheLocale: Boolean = true
    ): PaginaAnnunci {
        val sessionId = profiloRepo.ottieniSessioneValida()

        val pagina = remote.getListaIdAnnunci(
            sessionId = sessionId,
            beforeCreatedAt = beforeCreatedAt,
            category = category,
            text = text,
            deliveryMethod = deliveryMethod,
            maxDistanceKm = maxDistanceKm,
            latitude = latitude,
            longitude = longitude
        )

        val idUnici = pagina.results.distinct()
        val annunci = mutableListOf<Annuncio>()
        val daSalvareInCache = mutableListOf<Annuncio>()

        for (id in idUnici) {
            val locale = if (usaCacheLocale) {
                annuncioDao.getAnnuncioById(id)?.toAnnuncio()
            } else {
                null
            }

            if (locale != null) {
                annunci.add(locale)
            } else {
                val dto = runCatching {
                    remote.getDettaglioAnnuncio(sessionId, id)
                }.getOrNull()

                if (dto != null) {
                    val annuncio = dto.toAnnuncio()
                    annunci.add(annuncio)
                    daSalvareInCache.add(annuncio)
                }
            }
        }

        daSalvareInCache.forEach { annuncioDao.inserisciAnnuncio(it.toEntity()) }

        return PaginaAnnunci(
            annunci = annunci,
            nextBeforeCreatedAt = pagina.nextBeforeCreatedAt
        )
    }

    suspend fun pubblicaAnnuncio(
        titolo: String,
        descrizione: String,
        prezzo: Double,
        categoriaId: String,
        modalitaConsegna: String,
        immagineBase64: String,
        latitude: Double? = null,
        longitude: Double? = null
    ): Annuncio {
        val sessionId = profiloRepo.ottieniSessioneValida()

        val delivery = if (modalitaConsegna == ModalitaConsegna.A_MANO) {
            require(latitude != null && longitude != null) {
                "Coordinate GPS obbligatorie per la consegna a mano."
            }
            DeliveryDto(
                method = ModalitaConsegna.A_MANO,
                pickup = PickupLocationDto(
                    latitude = latitude,
                    longitude = longitude
                )
            )
        } else {
            DeliveryDto(method = ModalitaConsegna.PER_POSTA)
        }

        val input = ListingInputDto(
            category = categoriaId,
            title = titolo,
            description = descrizione,
            price = prezzo,
            delivery = delivery,
            image = immagineBase64.takeIf { it.isNotBlank() }
        )

        val creato = remote.creaAnnuncio(sessionId, input).toAnnuncio()
        annuncioDao.inserisciAnnuncio(creato.toEntity())
        return creato
    }

    suspend fun ritiraAnnuncio(listingId: Int) {
        val sessionId = profiloRepo.ottieniSessioneValida()
        remote.ritiraAnnuncio(sessionId, listingId)
        annuncioDao.eliminaAnnuncio(listingId)
    }

    suspend fun acquistaAnnuncio(listingId: Int): PurchaseConfirmationDto {
        val sessionId = profiloRepo.ottieniSessioneValida()
        return remote.acquistaAnnuncio(sessionId, listingId)
    }

    suspend fun caricaProfiloVenditore(userId: Int): PublicUserDto {
        val sessionId = profiloRepo.ottieniSessioneValida()
        return remote.getProfiloPubblico(sessionId, userId)
    }

    suspend fun caricaCategorie(lang: String = "IT"): List<CategoryEntryDto> {
        val sessionId = profiloRepo.ottieniSessioneValida()
        return remote.getCategorie(sessionId, lang)
    }

    suspend fun caricaTerminiAcquirente(lang: String = "IT"): String {
        val sessionId = profiloRepo.ottieniSessioneValida()
        return remote.getTerminiAcquirente(sessionId, lang)
    }

    suspend fun caricaTerminiVenditore(lang: String = "IT"): String {
        val sessionId = profiloRepo.ottieniSessioneValida()
        return remote.getTerminiVenditore(sessionId, lang)
    }

    suspend fun caricaMieiAnnunci(): List<Annuncio> {
        val sessionId = profiloRepo.ottieniSessioneValida()
        val ids = remote.getMieiAnnunciId(sessionId).results.distinct()
        return ids.mapNotNull { id ->
            annuncioDao.getAnnuncioById(id)?.toAnnuncio()
                ?: runCatching {
                    remote.getDettaglioAnnuncio(sessionId, id).toAnnuncio().also {
                        annuncioDao.inserisciAnnuncio(it.toEntity())
                    }
                }.getOrNull()
        }
    }

    suspend fun caricaMieVendite(): List<Annuncio> {
        val sessionId = profiloRepo.ottieniSessioneValida()
        val ids = remote.getMieVenditeId(sessionId).results.distinct()
        return ids.mapNotNull { id ->
            runCatching { remote.getDettaglioAnnuncio(sessionId, id).toAnnuncio() }.getOrNull()
        }
    }
}