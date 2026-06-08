package com.example.ui

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import com.example.BuildConfig
import com.example.data.LeadEntity
import com.example.data.LeadRepository
import com.example.data.SearchQueryEntity
import com.squareup.moshi.Types
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

sealed interface GenerationState {
    object Idle : GenerationState
    object Loading : GenerationState
    data class Success(val query: SearchQueryEntity, val leads: List<LeadEntity>) : GenerationState
    data class Error(val message: String) : GenerationState
}

class LeadViewModel(private val repository: LeadRepository) : ViewModel() {

    // Input fields for search
    private val _locationInput = MutableStateFlow("")
    val locationInput: StateFlow<String> = _locationInput.asStateFlow()

    private val _industryInput = MutableStateFlow("")
    val industryInput: StateFlow<String> = _industryInput.asStateFlow()

    private val _searchQueryPreset = MutableStateFlow("")
    val searchQueryPreset: StateFlow<String> = _searchQueryPreset.asStateFlow()

    // Active Generation State
    private val _generationState = MutableStateFlow<GenerationState>(GenerationState.Idle)
    val generationState: StateFlow<GenerationState> = _generationState.asStateFlow()

    // Search query records history
    val allSearchQueries: StateFlow<List<SearchQueryEntity>> = repository.allSearchQueries
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(5000),
            initialValue = emptyList()
        )

    // Current selected query for active viewing
    private val _selectedQueryId = MutableStateFlow<Int?>(null)
    val selectedQueryId: StateFlow<Int?> = _selectedQueryId.asStateFlow()

    private val _selectedQuery = MutableStateFlow<SearchQueryEntity?>(null)
    val selectedQuery: StateFlow<SearchQueryEntity?> = _selectedQuery.asStateFlow()

    // Reactive leads for the currently selected query ID
    val selectedLeads: StateFlow<List<LeadEntity>> = _selectedQueryId
        .flatMapLatest { queryId ->
            if (queryId != null) {
                repository.getLeadsForQuery(queryId)
            } else {
                flowOf(emptyList())
            }
        }
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(5000),
            initialValue = emptyList()
        )

    init {
        // Look up BuildConfig.GEMINI_API_KEY
        val apiKey = BuildConfig.GEMINI_API_KEY
        if (apiKey.isEmpty() || apiKey == "MY_GEMINI_API_KEY") {
            // Note for developer or user: API Key is unconfigured
        }
    }

    fun updateLocation(location: String) {
        _locationInput.value = location
    }

    fun updateIndustry(industry: String) {
        _industryInput.value = industry
    }

    fun applySearchPreset(preset: String) {
        _searchQueryPreset.value = preset
        // Extract location and industry type from the preset if possible
        // Expected presets are e.g. "Hospitals in Mumbai", "Textile Factories in Surat", "Schools in Delhi"
        val regex = Regex("(?i)(.*)\\s+in\\s+(.*)")
        val match = regex.find(preset)
        if (match != null) {
            val industry = match.groupValues[1].trim()
            val location = match.groupValues[2].trim()
            _industryInput.value = industry
            _locationInput.value = location
        } else {
            _industryInput.value = preset
            _locationInput.value = ""
        }
    }

    /**
     * Triggers the simulation and extraction process.
     */
    fun triggerLeadGeneration() {
        val location = _locationInput.value.trim()
        val industry = _industryInput.value.trim()
        val queryText = if (location.isNotEmpty()) {
            "$industry in $location"
        } else {
            industry
        }

        if (location.isEmpty() || industry.isEmpty()) {
            _generationState.value = GenerationState.Error("Please provide both a search location and industry type.")
            return
        }

        _generationState.value = GenerationState.Loading
        _selectedQueryId.value = null
        _selectedQuery.value = null

        viewModelScope.launch {
            try {
                val apiKey = BuildConfig.GEMINI_API_KEY
                val queryEntity = repository.simulateDiscoveryAndExtract(
                    location = location,
                    industryType = industry,
                    queryText = queryText,
                    apiKey = apiKey
                )

                if (queryEntity != null) {
                    _selectedQueryId.value = queryEntity.id
                    _selectedQuery.value = queryEntity
                    _generationState.value = GenerationState.Idle // Clear loading, now we display via selection
                } else {
                    _generationState.value = GenerationState.Error("An error occurred: Extraction returned null.")
                }
            } catch (e: Exception) {
                _generationState.value = GenerationState.Error(e.message ?: "Failed simulator during field extraction.")
            }
        }
    }

    fun selectQuery(query: SearchQueryEntity) {
        _selectedQueryId.value = query.id
        _selectedQuery.value = query
        _generationState.value = GenerationState.Idle
        // Auto populate fields for editing convenience
        _locationInput.value = query.location
        _industryInput.value = query.industryType
    }

    fun deleteQuery(queryId: Int) {
        viewModelScope.launch {
            repository.deleteSearchQueryById(queryId)
            if (_selectedQueryId.value == queryId) {
                _selectedQueryId.value = null
                _selectedQuery.value = null
            }
        }
    }

    fun updateLeadField(lead: LeadEntity) {
        viewModelScope.launch {
            repository.updateLead(lead)
        }
    }

    fun deleteLead(leadId: Int) {
        viewModelScope.launch {
            repository.deleteLeadById(leadId)
        }
    }

    fun addNewLeadManually() {
        val qId = _selectedQueryId.value ?: return
        viewModelScope.launch {
            val dummyLead = LeadEntity(
                queryId = qId,
                companyName = "New Business Entry",
                typeOfIndustry = _selectedQuery.value?.industryType ?: "Standard",
                fullAddress = "Manual Address Input",
                phoneNumber = "+91-",
                emailAddress = "contact@example.com",
                contactPerson = "Name (Designation)",
                numberOfEmployees = "Unknown"
            )
            repository.insertSingleLead(dummyLead)
        }
    }

    /**
     * Formats current active leads into clean minified JSON as requested.
     */
    fun formatActiveLeadsAsJsonString(leads: List<LeadEntity>): String {
        if (leads.isEmpty()) return "[]"
        try {
            val moshi = com.example.api.RetrofitClient.moshiInstance
            // Convert LeadEntity to a Map representation to match the precise key names required.
            val listData: List<Map<String, String?>> = leads.map { entity ->
                mapOf(
                    "company_name" to entity.companyName,
                    "type_of_industry" to entity.typeOfIndustry,
                    "full_address" to entity.fullAddress,
                    "phone_number" to entity.phoneNumber,
                    "email_address" to entity.emailAddress,
                    "contact_person" to entity.contactPerson,
                    "number_of_employees" to entity.numberOfEmployees
                )
            }
            val mapType = Types.newParameterizedType(
                List::class.java,
                Types.newParameterizedType(Map::class.java, String::class.java, String::class.java)
            )
            return moshi.adapter<List<Map<String, String?>>>(mapType).toJson(listData)
        } catch (e: Exception) {
            return "[]"
        }
    }
}

class LeadViewModelFactory(private val repository: LeadRepository) : ViewModelProvider.Factory {
    override fun <T : ViewModel> create(modelClass: Class<T>): T {
        if (modelClass.isAssignableFrom(LeadViewModel::class.java)) {
            @Suppress("UNCHECKED_CAST")
            return LeadViewModel(repository) as T
        }
        throw IllegalArgumentException("Unknown ViewModel class")
    }
}
