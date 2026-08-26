package com.example.data.repository

import com.example.data.local.AppDatabase
import com.example.data.model.ExchangeRateEntity
import com.example.data.model.MonitoredContactEntity
import com.example.data.model.TransactionEntity
import com.example.data.model.UserEntity
import kotlinx.coroutines.flow.Flow

class AppRepository(private val database: AppDatabase) {

    // User Operations
    val allUsers: Flow<List<UserEntity>> = database.userDao().getAllUsers()

    suspend fun getUserById(id: Long): UserEntity? = database.userDao().getUserById(id)

    suspend fun getUserByUsername(username: String): UserEntity? =
        database.userDao().getUserByUsername(username)

    suspend fun insertUser(user: UserEntity): Long = database.userDao().insertUser(user)

    suspend fun updateUser(user: UserEntity) = database.userDao().updateUser(user)

    suspend fun deleteUser(user: UserEntity) = database.userDao().deleteUser(user)

    suspend fun getUsersCount(): Int = database.userDao().getUsersCount()

    // Exchange Rate Operations
    val allRates: Flow<List<ExchangeRateEntity>> = database.exchangeRateDao().getAllRates()

    suspend fun getRateByCode(code: String): ExchangeRateEntity? =
        database.exchangeRateDao().getRateByCode(code)

    suspend fun updateRate(rate: ExchangeRateEntity) =
        database.exchangeRateDao().insertOrUpdate(rate)

    suspend fun insertRates(rates: List<ExchangeRateEntity>) =
        database.exchangeRateDao().insertAll(rates)

    // Monitored Contacts Operations
    val allContacts: Flow<List<MonitoredContactEntity>> =
        database.monitoredContactDao().getAllContacts()

    suspend fun getActiveContacts(): List<MonitoredContactEntity> =
        database.monitoredContactDao().getActiveContacts()

    suspend fun insertContact(contact: MonitoredContactEntity): Long =
        database.monitoredContactDao().insertContact(contact)

    suspend fun updateContact(contact: MonitoredContactEntity) =
        database.monitoredContactDao().updateContact(contact)

    suspend fun deleteContact(contact: MonitoredContactEntity) =
        database.monitoredContactDao().deleteContact(contact)

    // Transaction Operations
    val allTransactions: Flow<List<TransactionEntity>> =
        database.transactionDao().getAllTransactions()

    val unassignedArchivedTransactions: Flow<List<TransactionEntity>> =
        database.transactionDao().getUnassignedArchivedTransactions()

    val completedTransactions: Flow<List<TransactionEntity>> =
        database.transactionDao().getCompletedTransactions()

    val postedTransactions: Flow<List<TransactionEntity>> =
        database.transactionDao().getPostedTransactions()

    fun getTransactionsForUser(userId: Long): Flow<List<TransactionEntity>> =
        database.transactionDao().getTransactionsByUserId(userId)

    suspend fun getTransactionById(id: Long): TransactionEntity? =
        database.transactionDao().getTransactionById(id)

    suspend fun insertTransaction(transaction: TransactionEntity): Long =
        database.transactionDao().insertTransaction(transaction)

    suspend fun insertTransactions(transactions: List<TransactionEntity>) =
        database.transactionDao().insertAll(transactions)

    suspend fun updateTransaction(transaction: TransactionEntity) =
        database.transactionDao().updateTransaction(transaction)

    suspend fun deleteTransaction(transaction: TransactionEntity) =
        database.transactionDao().deleteTransaction(transaction)

    suspend fun deleteTransactionById(id: Long) =
        database.transactionDao().deleteTransactionById(id)

    suspend fun setPostedStatus(id: Long, isPosted: Boolean) =
        database.transactionDao().setPostedStatus(id, isPosted)

    suspend fun transferTransactionToUser(transactionId: Long, newUserId: Long, newUsername: String) =
        database.transactionDao().transferTransactionToUser(transactionId, newUserId, newUsername)

    suspend fun claimAndCompleteArchivedTransaction(id: Long, invoices: String, userId: Long, username: String) =
        database.transactionDao().claimAndCompleteArchivedTransaction(id, invoices, userId, username)
}
