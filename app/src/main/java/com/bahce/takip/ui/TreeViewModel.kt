package com.bahce.takip.ui

import android.app.Application
import android.net.Uri
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.bahce.takip.BahceApp
import com.bahce.takip.data.Tree
import com.bahce.takip.data.TreePhoto
import com.bahce.takip.data.TreeRepository
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

class TreeViewModel(application: Application) : AndroidViewModel(application) {

    private val repo: TreeRepository = (application as BahceApp).repository

    val trees: StateFlow<List<Tree>> = repo.trees()
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), emptyList())

    fun tree(id: Long) = repo.tree(id)

    fun photos(treeId: Long) = repo.photos(treeId)

    fun addTree(name: String, type: String, plantingDate: String?, coverUri: Uri?, onDone: () -> Unit) {
        viewModelScope.launch {
            runCatching { repo.addTree(name, type, plantingDate, coverUri) }
                .onSuccess { onDone() }
        }
    }

    fun addPhoto(treeId: Long, uri: Uri) {
        viewModelScope.launch {
            runCatching { repo.addPhoto(treeId, uri) }
        }
    }

    fun setCover(tree: Tree, photo: TreePhoto) {
        viewModelScope.launch {
            repo.setCover(tree, photo)
        }
    }

    fun deleteTree(tree: Tree) {
        viewModelScope.launch {
            repo.deleteTree(tree)
        }
    }
}
