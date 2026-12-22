package com.example.ibuy.data.local

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import kotlinx.coroutines.flow.Flow

@Dao
interface AnnuncioDao {
    @Query("SELECT * FROM annunci ORDER BY id DESC")
    fun osservaTuttiGliAnnunci(): Flow<List<AnnuncioEntity>>

    @Query("SELECT * FROM annunci WHERE id = :id LIMIT 1")
    suspend fun getAnnuncioById(id: Int): AnnuncioEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun inserisciAnnuncio(annuncio: AnnuncioEntity)

    @Query("DELETE FROM annunci WHERE id = :id")
    suspend fun eliminaAnnuncio(id: Int)
}