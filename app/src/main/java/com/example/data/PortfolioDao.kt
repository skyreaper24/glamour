package com.example.data

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import kotlinx.coroutines.flow.Flow

@Dao
interface PortfolioDao {
    @Query("SELECT * FROM portfolio_photos ORDER BY timestamp DESC")
    fun getAllPhotos(): Flow<List<PortfolioPhoto>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertPhoto(photo: PortfolioPhoto): Long

    @Query("DELETE FROM portfolio_photos WHERE id = :id")
    suspend fun deletePhotoById(id: Long)

    @Query("DELETE FROM portfolio_photos")
    suspend fun deleteAllPhotos()
}
