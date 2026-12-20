package com.invoice.oneclick.data.repository

import com.invoice.oneclick.data.local.dao.ItemDao
import com.invoice.oneclick.data.local.entity.ItemEntity
import com.invoice.oneclick.domain.model.Item
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

class ItemRepository(private val dao: ItemDao) {
    val allItems: Flow<List<Item>> = dao.getAllItems().map { list ->
        list.map { it.toDomain() }
    }

    fun searchItems(query: String): Flow<List<Item>> {
        return dao.searchItems(query).map { list ->
            list.map { it.toDomain() }
        }
    }

    suspend fun getItemById(id: Long): Item? {
        return dao.getItemById(id)?.toDomain()
    }

    suspend fun insertItem(item: Item): Long {
        return dao.insertItem(ItemEntity.fromDomain(item))
    }

    suspend fun updateItem(item: Item) {
        dao.updateItem(ItemEntity.fromDomain(item))
    }

    suspend fun deleteItem(item: Item) {
        dao.deleteItem(ItemEntity.fromDomain(item))
    }
}
