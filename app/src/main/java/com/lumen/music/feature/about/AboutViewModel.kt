package com.lumen.music.feature.about

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import javax.inject.Inject

@HiltViewModel
class AboutViewModel
    @Inject
    constructor(
        catalog: LicenseCatalog,
    ) : ViewModel() {
        private val loaded = MutableStateFlow<List<LicenseProject>>(emptyList())
        val projects: StateFlow<List<LicenseProject>> = loaded.asStateFlow()

        init {
            viewModelScope.launch { loaded.value = catalog.projects() }
        }
    }
