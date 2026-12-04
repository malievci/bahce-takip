package com.bahce.takip

import android.app.Application
import com.bahce.takip.data.AppDatabase
import com.bahce.takip.data.PhotoStorage
import com.bahce.takip.data.TreeRepository

class BahceApp : Application() {
    val repository: TreeRepository by lazy {
        val db = AppDatabase.create(this)
        TreeRepository(db.treeDao(), PhotoStorage(this))
    }
}
