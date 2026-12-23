package com.example

import android.app.Application
import com.example.data.db.MyTargetDatabase
import com.example.data.repository.MyTargetRepository
import com.example.data.repository.RoomMyTargetRepository
import com.example.notifications.ReminderReceiver

class MyTargetApplication : Application() {

    val database: MyTargetDatabase by lazy { MyTargetDatabase.getInstance(this) }

    val repository: MyTargetRepository by lazy {
        RoomMyTargetRepository(database.myTargetDao())
    }

    override fun onCreate() {
        super.onCreate()
        ReminderReceiver.ensureChannel(this)
    }
}
