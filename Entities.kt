package com.example.data.model

import androidx.room.Entity
import androidx.room.PrimaryKey

@Entity(tableName = "users")
data class UserEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val username: String,
    val password: String,
    val isAdmin: Boolean = false,
    val canManageUsers: Boolean = false,
    val canManageContacts: Boolean = true,
    val canManageExchangeRates: Boolean = false,
    val canDelete: Boolean = false,
    val canPost: Boolean = true,
    val canEdit: Boolean = true,
    val canTransferDeposit: Boolean = false,
    val canViewAllBoxes: Boolean = false,
    val createdAt: Long = System.currentTimeMillis()
)

@Entity(tableName = "exchange_rates")
data class ExchangeRateEntity(
    @PrimaryKey val currencyCode: String, // SAR, USD, YER
    val currencyNameArabic: String,
    val currencySymbol: String,
    val rateToYer: Double,
    val updatedAt: Long = System.currentTimeMillis()
)

@Entity(tableName = "monitored_contacts")
data class MonitoredContactEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val name: String,
    val phoneNumberOrSender: String,
    val isEnabled: Boolean = true,
    val notes: String = "",
    val createdAt: Long = System.currentTimeMillis()
)

enum class TransactionType {
    DEPOSIT,          // إيداع
    EXPENSE_VOUCHER,  // سند صرف (يرجع للزبون من الإيداع أو صرف)
    CHARITY           // صدقة مباركة
}

@Entity(tableName = "transactions")
data class TransactionEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val type: String = TransactionType.DEPOSIT.name,
    val originalAmount: Double,
    val originalCurrency: String = "YER", // YER, SAR, USD
    val exchangeRateUsed: Double = 1.0,
    val amountYer: Double, // Net amount in YER (positive for deposit, negative for expense voucher/charity)
    val expenseVoucherAmountYer: Double = 0.0, // Extra expense voucher amount linked
    val sourceName: String, // Bank, Wallet, or Monitored Contact name
    val senderNumber: String = "",
    val rawMessage: String = "",
    val invoiceNumbers: String = "", // Comma-separated invoice tags
    val hasData: Boolean = true, // false = "مؤرشف بدون بيانات"
    val isPosted: Boolean = false, // مرحل
    val createdByUserId: Long,
    val createdByUsername: String,
    val notes: String = "",
    val timestamp: Long = System.currentTimeMillis(),
    val syncedViaBluetooth: Boolean = false
)

data class BluetoothTeamDevice(
    val deviceName: String,
    val address: String,
    val role: String, // "HOST" or "CLIENT"
    val isConnected: Boolean,
    val rssi: Int = -60,
    val lastSyncTime: Long = System.currentTimeMillis()
)
