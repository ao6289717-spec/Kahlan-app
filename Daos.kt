package com.example.data.local

import androidx.room.*
import com.example.data.model.ExchangeRateEntity
import com.example.data.model.MonitoredContactEntity
import com.example.data.model.TransactionEntity
import com.example.data.model.UserEntity
import kotlinx.coroutines.flow.Flow

@Dao
interface UserDao {
    @Query("SELECT * FROM users ORDER BY id ASC")
    fun getAllUsers(): Flow<List<UserEntity>>

    @Query("SELECT * FROM users WHERE id = :id LIMIT 1")
    suspend fun getUserById(id: Long): UserEntity?

    @Query("SELECT * FROM users WHERE username = :username LIMIT 1")
    suspend fun getUserByUsername(username: String): UserEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertUser(user: UserEntity): Long

    @Update
    suspend fun updateUser(user: UserEntity)

    @Delete
    suspend fun deleteUser(user: UserEntity)

    @Query("SELECT COUNT(*) FROM users")
    suspend fun getUsersCount(): Int
}

@Dao
interface ExchangeRateDao {
    @Query("SELECT * FROM exchange_rates ORDER BY currencyCode ASC")
    fun getAllRates(): Flow<List<ExchangeRateEntity>>

    @Query("SELECT * FROM exchange_rates WHERE currencyCode = :code LIMIT 1")
    suspend fun getRateByCode(code: String): ExchangeRateEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertOrUpdate(rate: ExchangeRateEntity)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertAll(rates: List<ExchangeRateEntity>)
}

@Dao
interface MonitoredContactDao {
    @Query("SELECT * FROM monitored_contacts ORDER BY name ASC")
    fun getAllContacts(): Flow<List<MonitoredContactEntity>>

    @Query("SELECT * FROM monitored_contacts WHERE isEnabled = 1")
    suspend fun getActiveContacts(): List<MonitoredContactEntity>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertContact(contact: MonitoredContactEntity): Long

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertAll(contacts: List<MonitoredContactEntity>)

    @Update
    suspend fun updateContact(contact: MonitoredContactEntity)

    @Delete
    suspend fun deleteContact(contact: MonitoredContactEntity)
}

@Dao
interface TransactionDao {
    @Query("SELECT * FROM transactions ORDER BY timestamp DESC")
    fun getAllTransactions(): Flow<List<TransactionEntity>>

    @Query("SELECT * FROM transactions WHERE createdByUserId = :userId ORDER BY timestamp DESC")
    fun getTransactionsByUserId(userId: Long): Flow<List<TransactionEntity>>

    @Query("SELECT * FROM transactions WHERE hasData = 0 ORDER BY timestamp DESC")
    fun getUnassignedArchivedTransactions(): Flow<List<TransactionEntity>>

    @Query("SELECT * FROM transactions WHERE hasData = 1 ORDER BY timestamp DESC")
    fun getCompletedTransactions(): Flow<List<TransactionEntity>>

    @Query("SELECT * FROM transactions WHERE isPosted = 1 ORDER BY timestamp DESC")
    fun getPostedTransactions(): Flow<List<TransactionEntity>>

    @Query("SELECT * FROM transactions WHERE id = :id LIMIT 1")
    suspend fun getTransactionById(id: Long): TransactionEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertTransaction(transaction: TransactionEntity): Long

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertAll(transactions: List<TransactionEntity>)

    @Update
    suspend fun updateTransaction(transaction: TransactionEntity)

    @Delete
    suspend fun deleteTransaction(transaction: TransactionEntity)

    @Query("DELETE FROM transactions WHERE id = :id")
    suspend fun deleteTransactionById(id: Long)

    @Query("UPDATE transactions SET isPosted = :isPosted WHERE id = :id")
    suspend fun setPostedStatus(id: Long, isPosted: Boolean)

    @Query("UPDATE transactions SET createdByUserId = :newUserId, createdByUsername = :newUsername WHERE id = :transactionId")
    suspend fun transferTransactionToUser(transactionId: Long, newUserId: Long, newUsername: String)

    @Query("UPDATE transactions SET invoiceNumbers = :invoices, hasData = 1, createdByUserId = :userId, createdByUsername = :username WHERE id = :id")
    suspend fun claimAndCompleteArchivedTransaction(id: Long, invoices: String, userId: Long, username: String)
}
