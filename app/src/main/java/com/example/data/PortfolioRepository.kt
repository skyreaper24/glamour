package com.example.data

import kotlinx.coroutines.flow.Flow

class PortfolioRepository(private val portfolioDao: PortfolioDao) {
    val allPhotos: Flow<List<PortfolioPhoto>> = portfolioDao.getAllPhotos()

    suspend fun insert(photo: PortfolioPhoto): Long {
        return portfolioDao.insertPhoto(photo)
    }

    suspend fun deleteById(id: Long) {
        portfolioDao.deletePhotoById(id)
    }

    suspend fun deleteAll() {
        portfolioDao.deleteAllPhotos()
    }
}
