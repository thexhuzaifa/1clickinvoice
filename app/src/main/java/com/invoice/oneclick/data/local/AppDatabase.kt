package com.invoice.oneclick.data.local

import android.content.Context
import androidx.room.Database
import androidx.room.Room
import androidx.room.RoomDatabase
import com.invoice.oneclick.data.local.dao.BusinessProfileDao
import com.invoice.oneclick.data.local.dao.ClientDao
import com.invoice.oneclick.data.local.dao.InvoiceDao
import com.invoice.oneclick.data.local.dao.ItemDao
import com.invoice.oneclick.data.local.entity.BusinessProfileEntity
import com.invoice.oneclick.data.local.entity.ClientEntity
import com.invoice.oneclick.data.local.entity.InvoiceEntity
import com.invoice.oneclick.data.local.entity.InvoiceLineItemEntity
import com.invoice.oneclick.data.local.entity.ItemEntity

@Database(
    entities = [
        BusinessProfileEntity::class,
        ClientEntity::class,
        ItemEntity::class,
        InvoiceEntity::class,
        InvoiceLineItemEntity::class
    ],
    version = 2,
    exportSchema = false
)
abstract class AppDatabase : RoomDatabase() {
    abstract fun businessProfileDao(): BusinessProfileDao
    abstract fun clientDao(): ClientDao
    abstract fun itemDao(): ItemDao
    abstract fun invoiceDao(): InvoiceDao

    companion object {
        @Volatile
        private var INSTANCE: AppDatabase? = null

        fun getDatabase(context: Context): AppDatabase {
            return INSTANCE ?: synchronized(this) {
                val instance = Room.databaseBuilder(
                    context.applicationContext,
                    AppDatabase::class.java,
                    "invoice_maker_db"
                )
                    .fallbackToDestructiveMigration(true)
                    .build()
                INSTANCE = instance
                instance
            }
        }
    }
}
