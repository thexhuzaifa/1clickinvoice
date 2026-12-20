package com.invoice.oneclick.data.local.entity

import androidx.room.Entity
import androidx.room.PrimaryKey
import com.invoice.oneclick.domain.model.Client

@Entity(tableName = "clients")
data class ClientEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val name: String,
    val phone: String,
    val email: String,
    val address: String
) {
    fun toDomain(): Client = Client(
        id = id,
        name = name,
        phone = phone,
        email = email,
        address = address
    )

    companion object {
        fun fromDomain(domain: Client): ClientEntity = ClientEntity(
            id = domain.id,
            name = domain.name,
            phone = domain.phone,
            email = domain.email,
            address = domain.address
        )
    }
}
