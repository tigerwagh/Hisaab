package com.girish.hisaab.data.db

import androidx.room.Room
import androidx.test.core.app.ApplicationProvider

fun testDatabase(): AppDatabase =
    Room.inMemoryDatabaseBuilder(ApplicationProvider.getApplicationContext(), AppDatabase::class.java)
        .addCallback(TxnRulesCallback)
        .allowMainThreadQueries()
        .build()
