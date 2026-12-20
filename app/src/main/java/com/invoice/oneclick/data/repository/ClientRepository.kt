package com.invoice.oneclick.data.repository

import com.invoice.oneclick.data.local.dao.ClientDao
import com.invoice.oneclick.data.local.entity.ClientEntity
import com.invoice.oneclick.domain.model.Client
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

class ClientRepository(private val dao: ClientDao) {
    val allClients: Flow<List<Client>> = dao.getAllClients().map { list ->
        list.map { it.toDomain() }
    }

    fun searchClients(query: String): Flow<List<Client>> {
        return dao.searchClients(query).map { list ->
            list.map { it.toDomain() }
        }
    }

    suspend fun getClientById(id: Long): Client? {
        return dao.getClientById(id)?.toDomain()
    }

    suspend fun insertClient(client: Client): Long {
        return dao.insertClient(ClientEntity.fromDomain(client))
    }

    suspend fun updateClient(client: Client) {
        dao.updateClient(ClientEntity.fromDomain(client))
    }

    suspend fun deleteClient(client: Client) {
        dao.deleteClient(ClientEntity.fromDomain(client))
    }
}
