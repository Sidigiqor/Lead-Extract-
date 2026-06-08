package com.example.data

import androidx.room.Entity
import androidx.room.ForeignKey
import androidx.room.Index
import androidx.room.PrimaryKey
import com.squareup.moshi.Json
import com.squareup.moshi.JsonClass

/**
 * Represents an individual search query executed by the user.
 */
@Entity(tableName = "search_queries")
data class SearchQueryEntity(
    @PrimaryKey(autoGenerate = true) val id: Int = 0,
    val queryText: String,
    val location: String,
    val industryType: String,
    val timestamp: Long = System.currentTimeMillis()
)

/**
 * Represents a business lead extracted under a specific search query.
 */
@Entity(
    tableName = "leads",
    foreignKeys = [
        ForeignKey(
            entity = SearchQueryEntity::class,
            parentColumns = ["id"],
            childColumns = ["queryId"],
            onDelete = ForeignKey.CASCADE
        )
    ],
    indices = [Index(value = ["queryId"])]
)
data class LeadEntity(
    @PrimaryKey(autoGenerate = true) val id: Int = 0,
    val queryId: Int,
    val companyName: String,
    val typeOfIndustry: String,
    val fullAddress: String,
    val phoneNumber: String?,
    val emailAddress: String?,
    val contactPerson: String?,
    val numberOfEmployees: String?
)

/**
 * Moshi-compatible data class for parsing Gemini's raw extraction output.
 */
@JsonClass(generateAdapter = true)
data class LeadJson(
    @Json(name = "company_name") val companyName: String?,
    @Json(name = "type_of_industry") val typeOfIndustry: String?,
    @Json(name = "full_address") val fullAddress: String?,
    @Json(name = "phone_number") val phoneNumber: String?,
    @Json(name = "email_address") val emailAddress: String?,
    @Json(name = "contact_person") val contactPerson: String?,
    @Json(name = "number_of_employees") val numberOfEmployees: String?
)
