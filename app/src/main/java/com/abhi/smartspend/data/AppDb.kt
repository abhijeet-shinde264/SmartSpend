package com.abhi.smartspend.data


import android.content.Context
import androidx.room.Database
import androidx.room.Room
import androidx.room.RoomDatabase

@Database(
    entities = [
        Txn::class,
        Category::class,
        Budget::class,
        SavingsGoal::class,
        Emi::class,
        EmiPayment::class
    ],
    version = 2,
    exportSchema = false
)
abstract class AppDb : RoomDatabase() {

    abstract fun dao(): AppDao

    companion object {

        fun create(ctx: Context): AppDb =

            Room.databaseBuilder(
                ctx.applicationContext,
                AppDb::class.java,
                "smartspend.db"
            ).build()
    }
}