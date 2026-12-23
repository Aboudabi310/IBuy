package com.example.ibuy.data.remote

import android.util.Log
import io.ktor.client.HttpClient
import io.ktor.client.call.body
import io.ktor.client.engine.HttpClientEngine
import io.ktor.client.engine.okhttp.OkHttp
import io.ktor.client.plugins.contentnegotiation.ContentNegotiation
import io.ktor.client.request.delete
import io.ktor.client.request.get
import io.ktor.client.request.header
import io.ktor.client.request.parameter
import io.ktor.client.request.patch
import io.ktor.client.request.post
import io.ktor.client.request.setBody
import io.ktor.client.statement.HttpResponse
import io.ktor.http.ContentType
import io.ktor.http.contentType
import io.ktor.http.isSuccess
import io.ktor.serialization.kotlinx.json.json
import kotlinx.serialization.ExperimentalSerializationApi
import kotlinx.serialization.json.Json

class IBuyApiException(
    val statusCode: Int,
    val errorCode: String?,
    override val message: String
) : Exception(message)

@OptIn(ExperimentalSerializationApi::class)
fun creaIBuyHttpClient(engine: HttpClientEngine = OkHttp.create()): HttpClient {
    return HttpClient(engine) {
        install(ContentNegotiation) {
            json(
                Json {
                    ignoreUnknownKeys = true
                    isLenient = true
                    explicitNulls = false
                }
            )
        }
    }
}

class IBuyRemoteDataSource(
    private val client: HttpClient,
    private val baseUrl: String = "https://develop.ewlab.di.unimi.it/mc/2627"
) {
    private suspend inline fun <reified T> gestisciRisposta(response: HttpResponse): T {
        if (response.status.isSuccess()) {
            return response.body()
        }
        val erroreApi = runCatching { response.body<ApiErrorDto>() }.getOrNull()//serve a non far restituire null senza far crashare l'app in caso il server non mandi alcun JSON
        val dettaglio = erroreApi?.details?.entries?.joinToString("\n") { (campo, msg) ->
            "$campo: $msg"
        }
        val messaggio = dettaglio?.takeIf { it.isNotBlank() }//se dettaglio è null scrive ERRORE server HTTP 400
            ?: erroreApi?.message
            ?: "Errore server HTTP ${response.status.value}"
        throw IBuyApiException(
            statusCode = response.status.value,
            errorCode = erroreApi?.code,
            message = messaggio
        )
    }

    // 1. Registrazione primo avvio (POST /users)
    suspend fun registraUtente(): UserSessionDto { //UserSessionDto cattura userId e SessionId in una scatola per poi salvarli nel telefono
        return gestisciRisposta(client.post("$baseUrl/users"))
    }

    // 2. Profilo privato (GET /users/me )
    suspend fun getMioProfilo(sessionId: String): UserDto {
        val response = client.get("$baseUrl/users/me") {
            header("x-session-id", sessionId)
        }
        return gestisciRisposta(response)
    }
    //(PATCH /users/me)
    suspend fun aggiornaMioProfilo(sessionId: String, aggiorna: UserUpdateParamsDto): UserDto {
        val response = client.patch("$baseUrl/users/me") {
            header("x-session-id", sessionId)
            contentType(ContentType.Application.Json)
            setBody(aggiorna)
        }
        return gestisciRisposta(response)
    }

    // 3. Profilo pubblico venditore (GET /users/{userId})
    suspend fun getProfiloPubblico(sessionId: String, userId: Int): PublicUserDto {
        val response = client.get("$baseUrl/users/$userId") {
            header("x-session-id", sessionId)
        }
        return gestisciRisposta(response)
    }

    // 4. Lista ID annunci attivi in vetrina (GET /listings)
    suspend fun getListaIdAnnunci(
        sessionId: String,
        beforeCreatedAt: String? = null,
        category: String? = null,
        text: String? = null,
        deliveryMethod: String? = null,
        maxDistanceKm: Double? = null,
        latitude: Double? = null,
        longitude: Double? = null
    ): ListingPageDto {
        val response = client.get("$baseUrl/listings") {
            header("x-session-id", sessionId)
            beforeCreatedAt?.let { parameter("beforeCreatedAt", it) }
            category?.takeIf { it.isNotBlank() }?.let { parameter("category", it) }
            text?.takeIf { it.isNotBlank() }?.let { parameter("text", it) }
            deliveryMethod?.takeIf { it.isNotBlank() }?.let { parameter("deliveryMethod", it) }
            if (maxDistanceKm != null && latitude != null && longitude != null) {
                parameter("maxDistanceKm", maxDistanceKm)
                parameter("latitude", latitude)
                parameter("longitude", longitude)
            }
        }
        return gestisciRisposta(response)
    }

    // 5. Dettaglio singolo annuncio per caching locale (GET /listings/{listingId})
    suspend fun getDettaglioAnnuncio(sessionId: String, listingId: Int): ListingDto {
        val response = client.get("$baseUrl/listings/$listingId") {
            header("x-session-id", sessionId) //per superare il lucchetto dell swagger
        }
        return gestisciRisposta(response)
    }

    // 6. Creazione nuova inserzione (POST /listings)
    suspend fun creaAnnuncio(sessionId: String, input: ListingInputDto): ListingDto {
        Log.d("IBUY_DEBUG", "DELIVERY INVIATO: ${input.delivery}")
        val response = client.post("$baseUrl/listings") {
            header("x-session-id", sessionId)
            contentType(ContentType.Application.Json)
            setBody(input)
        }
        return gestisciRisposta(response)
    }

    // 7. Ritiro annuncio (DELETE /listings/{listingId})
    suspend fun ritiraAnnuncio(sessionId: String, listingId: Int) {
        val response = client.delete("$baseUrl/listings/$listingId") {
            header("x-session-id", sessionId)
        }
        if (!response.status.isSuccess()) {
            gestisciRisposta<Unit>(response)
        }
    }

    // 8. I miei annunci attivi e le mie vendite
    suspend fun getMieiAnnunciId(sessionId: String): IdListResponseDto {
        val response = client.get("$baseUrl/users/me/listings") {
            header("x-session-id", sessionId)
        }
        return gestisciRisposta(response)
    }

    suspend fun getMieVenditeId(sessionId: String): IdListResponseDto {
        val response = client.get("$baseUrl/purchases/sales") {
            header("x-session-id", sessionId)
        }
        return gestisciRisposta(response)
    }

    // 9. Acquisto annuncio (POST /purchases)
    suspend fun acquistaAnnuncio(sessionId: String, listingId: Int): PurchaseConfirmationDto {
        val response = client.post("$baseUrl/purchases") {
            header("x-session-id", sessionId)
            contentType(ContentType.Application.Json)
            setBody(PurchaseInputDto(listingId))
        }
        return gestisciRisposta(response)
    }

    // 10. Categorie e Termini
    suspend fun getCategorie(sessionId: String, lang: String = "IT"): List<CategoryEntryDto> {
        val response = client.get("$baseUrl/categories") {
            header("x-session-id", sessionId)
            parameter("lang", lang)
        }
        return gestisciRisposta<CategoriesResponseDto>(response).results
    }

    suspend fun getTerminiAcquirente(sessionId: String, lang: String = "IT"): String {
        val response = client.get("$baseUrl/terms/buyer") {
            header("x-session-id", sessionId)
            parameter("lang", lang)
        }
        return gestisciRisposta<TermsResponseDto>(response).text
    }

    suspend fun getTerminiVenditore(sessionId: String, lang: String = "IT"): String {
        val response = client.get("$baseUrl/terms/seller") {
            header("x-session-id", sessionId)
            parameter("lang", lang)
        }
        return gestisciRisposta<TermsResponseDto>(response).text
    }
}