package com.rundiary.app.ui

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import com.rundiary.app.data.RecordRepository
import com.rundiary.app.data.RunRecord
import kotlinx.coroutines.flow.StateFlow

class AppViewModel(application: Application) : AndroidViewModel(application) {

    private val repository = RecordRepository(application)
    val records: StateFlow<List<RunRecord>> = repository.records

    fun save(record: RunRecord) = repository.upsert(record)

    fun delete(id: Long) = repository.delete(id)

    fun lastOutfit(): String? = repository.lastOutfit()
}
