package com.invoice.oneclick.data.local

import android.content.Context
import androidx.room.Database
import androidx.room.Room
import androidx.room.RoomDatabase
import androidx.sqlite.db.SupportSQLiteDatabase
import com.invoice.oneclick.data.local.dao.BusinessProfileDao
import com.invoice.oneclick.data.local.dao.ClientDao
import com.invoice.oneclick.data.local.dao.InvoiceDao
import com.invoice.oneclick.data.local.dao.ItemDao
import com.invoice.oneclick.data.local.entity.BusinessProfileEntity
import com.invoice.oneclick.data.local.entity.ClientEntity
import com.invoice.oneclick.data.local.entity.InvoiceEntity
import com.invoice.oneclick.data.local.entity.InvoiceLineItemEntity
import com.invoice.oneclick.data.local.entity.ItemEntity
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch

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
                    .addCallback(object : Callback() {
                        override fun onCreate(db: SupportSQLiteDatabase) {
                            super.onCreate(db)
                            INSTANCE?.let { database ->
                                CoroutineScope(Dispatchers.IO).launch {
                                    // Default Business Profile
                                    val profileDao = database.businessProfileDao()
                                    profileDao.insertOrUpdate(
                                        BusinessProfileEntity(
                                            id = 1,
                                            name = "1Click Solutions",
                                            phone = "+92 300 1234567",
                                            email = "info@1clicksolutions.com",
                                            address = "Main Boulevard, Lahore",
                                            currencyCode = "$ — USD",
                                            dateFormat = "DD/MM/YYYY",
                                            invoicePrefix = "INV-"
                                        )
                                    )

                                    // Default Items
                                    val itemDao = database.itemDao()
                                    itemDao.insertItem(ItemEntity(name = "Logo Design", defaultPrice = 150.0, unit = "Per project"))
                                    itemDao.insertItem(ItemEntity(name = "Web Development", defaultPrice = 1200.0, unit = "Per project"))
                                    itemDao.insertItem(ItemEntity(name = "Consultation", defaultPrice = 100.0, unit = "Hourly"))
                                    itemDao.insertItem(ItemEntity(name = "Maintenance", defaultPrice = 300.0, unit = "Monthly"))

                                    // Default Client
                                    val clientDao = database.clientDao()
                                    clientDao.insertClient(ClientEntity(name = "Ahmed Traders", phone = "+92 300 1112233", email = "ahmed@traders.com", address = "Main Market, Lahore"))
                                }
                            }
                        }
                    })
                    .build()
                INSTANCE = instance
                instance
            }
        }
    }
}
