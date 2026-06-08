package com.example.data

import android.util.Log
import com.example.api.Content
import com.example.api.GenerateContentRequest
import com.example.api.GenerationConfig
import com.example.api.Part
import com.example.api.RetrofitClient
import com.squareup.moshi.Types
import kotlinx.coroutines.flow.Flow
import java.util.Locale

class LeadRepository(private val leadDao: LeadDao) {

    val allSearchQueries: Flow<List<SearchQueryEntity>> = leadDao.getAllSearchQueries()

    fun getLeadsForQuery(queryId: Int): Flow<List<LeadEntity>> = leadDao.getLeadsForQuery(queryId)

    suspend fun getSearchQueryById(id: Int): SearchQueryEntity? = leadDao.getSearchQueryById(id)

    suspend fun deleteSearchQueryById(id: Int) = leadDao.deleteSearchQueryById(id)

    suspend fun updateLead(lead: LeadEntity) = leadDao.updateLead(lead)

    suspend fun deleteLeadById(leadId: Int) = leadDao.deleteLeadById(leadId)

    suspend fun insertSingleLead(lead: LeadEntity) = leadDao.insertSingleLead(lead)

    /**
     * Executes the lead generation operational workflow using the Gemini API.
     * Simulates discovery, extracts the target variables, and persists query + results to Room.
     */
    suspend fun simulateDiscoveryAndExtract(
        location: String,
        industryType: String,
        queryText: String,
        apiKey: String
    ): SearchQueryEntity? {
        if (apiKey.isBlank()) {
            throw IllegalArgumentException("Gemini API key is missing. Please configure it in your Secrets panel.")
        }

        // Construct a highly detailed prompt specifying the location and industry type.
        val userPrompt = """
            Perform Phase 1 (Digital Discovery Simulation) and Phase 2 (Targeted Field Extraction) for:
            Location/Target Country: $location
            Type of Industry: $industryType
            Search Input Context: "$queryText"

            Generate an array of 5 to 8 matching premium, exact, or highly realistic business/institution leads with complete details in the specified JSON array format.
        """.trimIndent()

        val systemInstructionText = """
            You are the Core Lead Generation Engine and Data Extraction Module for a high-performance business discovery applications.
            Your job is to help the user uncover, identify, and extract high-quality business leads (schools, universities, hospitals, factories, and industries) based on a specified location, target country, or industry type.

            You must execute these three phases strictly:

            1. DIGITAL DISCOVERY SIMULATION
            Search and index simulated leads across business directories, social platforms, and registries (like Justdial, IndiaMART, TradeIndia, Google Maps, Facebook, LinkedIn, Instagram, and official web directories). Ensure leads are highly relevant to the location and industry.

            2. TARGETED FIELD EXTRACTION
            For every single discovered lead, extract the following specific variables:
            - "company_name": Exact name of business or institution entity.
            - "type_of_industry": Industry classification (e.g., Higher Education, Healthcare Providers, Heavy Manufacturing).
            - "full_address": Complete physical address including street, city, state, postal code, and country.
            - "phone_number": Primary business contact or WhatsApp.
            - "email_address": Primary email address.
            - "contact_person": Name and designation of decision-makers if available, otherwise department name.
            - "number_of_employees": Approximate workforce size (e.g. "10-50", "250-500", "500+", or "Unknown").

            3. STRICT OUTPUT SPECIFICATION
            You must output data exclusively in a clean, minified JSON array format. Do not write any markdown wrappers, introductory words, summaries, or codeblock annotations.
            If a field cannot be found or inferred, populate it with null.

            Target Format Example:
            [
              {
                "company_name": "Apex Global Industries",
                "type_of_industry": "Manufacturing",
                "full_address": "Plot 45, GIDC Industrial Estate, Surat, Gujarat, 395023, India",
                "phone_number": "+91-9876543210",
                "email_address": "contact@apexglobal.in",
                "contact_person": "Rajesh Mehta (Managing Director)",
                "number_of_employees": "100-250"
              }
            ]
        """.trimIndent()

        val request = GenerateContentRequest(
            contents = listOf(
                Content(parts = listOf(Part(text = userPrompt)))
            ),
            generationConfig = GenerationConfig(
                responseMimeType = "application/json",
                temperature = 0.3
            ),
            systemInstruction = Content(
                parts = listOf(Part(text = systemInstructionText))
            )
        )

        try {
            val response = RetrofitClient.service.generateContent(apiKey, request)
            val jsonResponseText = response.candidates?.firstOrNull()?.content?.parts?.firstOrNull()?.text
                ?: throw IllegalStateException("Received empty response content from Gemini.")

            Log.d("LeadRepository", "Raw Response: $jsonResponseText")

            // Parse response JSON using Moshi
            val moshi = RetrofitClient.moshiInstance
            val adapter = moshi.adapter<List<LeadJson>>(Types.newParameterizedType(List::class.java, LeadJson::class.java))
            
            val leadJsonList = adapter.fromJson(jsonResponseText) 
                ?: throw IllegalStateException("Failed to parse the Gemini JSON response.")

            if (leadJsonList.isEmpty()) {
                throw IllegalStateException("The Gemini engine found no business leads matching the search criteria.")
            }

            // Create Search Query record
            val queryEntity = SearchQueryEntity(
                queryText = queryText,
                location = location,
                industryType = industryType
            )
            val queryId = leadDao.insertSearchQuery(queryEntity).toInt()

            // Save actual parsed leads to DB
            val leadEntities = leadJsonList.map { json ->
                LeadEntity(
                    queryId = queryId,
                    companyName = json.companyName ?: "Unknown Business",
                    typeOfIndustry = json.typeOfIndustry ?: industryType.replaceFirstChar { if (it.isLowerCase()) it.titlecase(Locale.ROOT) else it.toString() },
                    fullAddress = json.fullAddress ?: "N/A Address, $location",
                    phoneNumber = json.phoneNumber,
                    emailAddress = json.emailAddress,
                    contactPerson = json.contactPerson,
                    numberOfEmployees = json.numberOfEmployees ?: "Unknown"
                )
            }
            leadDao.insertLeads(leadEntities)

            return queryEntity.copy(id = queryId)
        } catch (e: Exception) {
            Log.e("LeadRepository", "Error sim/extracting leads", e)
            throw e
        }
    }
}
