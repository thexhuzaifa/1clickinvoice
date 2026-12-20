package com.invoice.oneclick.data.local.entity

import androidx.room.Entity
import androidx.room.PrimaryKey
import com.invoice.oneclick.domain.model.Item

@Entity(tableName = "items")
data class ItemEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val name: String,
    val defaultPrice: Double,
    val unit: String
) {
    fun toDomain(): Item = Item(
        id = id,
        name = name,
        defaultPrice = defaultPrice,
        unit = unit
    )

    companion object {
        fun fromDomain(domain: Item): ItemEntity = ItemEntity(
            id = domain.id,
            name = domain.name,
            defaultPrice = domain.defaultPrice,
            unit = domain.unit
        )
    }
}
