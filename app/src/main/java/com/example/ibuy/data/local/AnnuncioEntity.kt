package com.example.ibuy.data.local

import androidx.room.Entity
import androidx.room.PrimaryKey
import com.example.ibuy.data.model.Annuncio

@Entity(tableName = "annunci")
data class AnnuncioEntity(
    @PrimaryKey val id: Int,
    val sellerId: Int,
    val category: String,
    val title: String,
    val description: String,
    val price: Double,
    val image: String?,
    val deliveryMethod: String,
    val latitude: Double?,
    val longitude: Double?,
    val createdAt: String
) {
    fun toAnnuncio(): Annuncio = Annuncio(
        id = id,
        sellerId = sellerId,
        category = category,
        title = title,
        description = description,
        price = price,
        image = image,
        deliveryMethod = deliveryMethod,
        latitude = latitude,
        longitude = longitude,
        createdAt = createdAt
    )
}

fun Annuncio.toEntity(): AnnuncioEntity = AnnuncioEntity(
    id = id,
    sellerId = sellerId,
    category = category,
    title = title,
    description = description,
    price = price,
    image = image,
    deliveryMethod = deliveryMethod,
    latitude = latitude,
    longitude = longitude,
    createdAt = createdAt
)