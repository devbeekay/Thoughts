package com.beekay.thoughts.dao

import kotlinx.coroutines.flow.Flow
import androidx.room.*
import com.beekay.thoughts.model.Reminder

/**
 * Created by Krishna by 16-11-2020
 */
@Dao
interface ReminderDAO {

    @Query("SELECT * FROM reminder ORDER BY date_when DESC")
    fun getAllReminders(): Flow<List<Reminder>>

    @Insert(entity = Reminder::class, onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertReminder(reminder: Reminder)

    @Delete(entity = Reminder::class)
    suspend fun deleteReminder(reminder: Reminder)

    @Query("UPDATE reminder SET status = :i WHERE tag = :tag")
    suspend fun markReminder(tag: String, i: Int)

}