package com.example.data

import kotlinx.coroutines.flow.Flow

class PantryRepository(private val pantryDao: PantryDao) {
    val allItems: Flow<List<PantryItem>> = pantryDao.getAllItems()

    suspend fun insert(item: PantryItem) {
        pantryDao.insertItem(item)
    }

    suspend fun update(item: PantryItem) {
        pantryDao.updateItem(item)
    }

    suspend fun deleteById(id: Int) {
        pantryDao.deleteItemById(id)
    }

    suspend fun getItemByBarcode(barcode: String): PantryItem? {
        return pantryDao.getItemByBarcode(barcode)
    }

    suspend fun getItemByName(name: String): PantryItem? {
        return pantryDao.getItemByName(name)
    }

    suspend fun clearAll() {
        pantryDao.clearAll()
    }
}
