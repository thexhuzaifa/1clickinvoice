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
import com.invoice.oneclick.data.local.entity.PaymentEntity
import androidx.room.migration.Migration
import androidx.sqlite.db.SupportSQLiteDatabase

@Database(
    entities = [
        BusinessProfileEntity::class,
        ClientEntity::class,
        ItemEntity::class,
        InvoiceEntity::class,
        InvoiceLineItemEntity::class,
        PaymentEntity::class
    ],
    version = 3,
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
                    // Keeps existing invoices when updating from version 2; older versions are rebuilt as before.
                    .addMigrations(MIGRATION_2_3)
                    .fallbackToDestructiveMigration(true)
                    .build()
                INSTANCE = instance
                instance
            }
        }
    }
}

/**
 * Version 3 adds partial payments: invoices.amountPaid and the payments table.
 * Invoices already marked paid get one payment for their full total, so they stay paid.
 */
val MIGRATION_2_3 = object : Migration(2, 3) {
    override fun migrate(db: SupportSQLiteDatabase) {
        db.execSQL("ALTER TABLE `invoices` ADD COLUMN `amountPaid` REAL NOT NULL DEFAULT 0")
        db.execSQL(
            "CREATE TABLE IF NOT EXISTS `payments` (" +
                "`id` INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL, " +
                "`invoiceId` INTEGER NOT NULL, " +
                "`amount` REAL NOT NULL, " +
                "`paidAt` INTEGER NOT NULL, " +
                "`note` TEXT NOT NULL, " +
                "FOREIGN KEY(`invoiceId`) REFERENCES `invoices`(`id`) ON UPDATE NO ACTION ON DELETE CASCADE )"
        )
        db.execSQL("CREATE INDEX IF NOT EXISTS `index_payments_invoiceId` ON `payments` (`invoiceId`)")
        db.execSQL(
            "INSERT INTO `payments` (`invoiceId`, `amount`, `paidAt`, `note`) " +
                "SELECT `id`, `grandTotal`, COALESCE(`paidAt`, `createdAt`), 'Marked as paid' " +
                "FROM `invoices` WHERE UPPER(`status`) = 'PAID' AND `grandTotal` > 0"
        )
        db.execSQL("UPDATE `invoices` SET `amountPaid` = `grandTotal` WHERE UPPER(`status`) = 'PAID'")
    }
}
