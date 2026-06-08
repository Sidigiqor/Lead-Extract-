package com.example.data

import androidx.room.*
import kotlinx.coroutines.flow.Flow

@Dao
interface LeadDao {
    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertSearchQuery(query: SearchQueryEntity): Long

    @Query("SELECT * FROM search_queries ORDER BY timestamp DESC")
    fun getAllSearchQueries(): Flow<List<SearchQueryEntity>>

    @Query("SELECT * FROM search_queries WHERE id = :id LIMIT 1")
    suspend fun getSearchQueryById(id: Int): SearchQueryEntity?

    @Query("DELETE FROM search_queries WHERE id = :id")
    suspend fun deleteSearchQueryById(id: Int)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertLeads(leads: List<LeadEntity>)

    @Query("SELECT * FROM leads WHERE queryId = :queryId ORDER BY id ASC")
    fun getLeadsForQuery(queryId: Int): Flow<List<LeadEntity>>

    @Update
    suspend fun updateLead(lead: LeadEntity)

    @Query("DELETE FROM leads WHERE id = :leadId")
    suspend fun deleteLeadById(leadId: Int)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertSingleLead(lead: LeadEntity): Long
}
