package com.example.data.local

import android.content.Context
import androidx.room.Database
import androidx.room.Room
import androidx.room.RoomDatabase
import androidx.sqlite.db.SupportSQLiteDatabase
import com.example.data.model.ExchangeRateEntity
import com.example.data.model.MonitoredContactEntity
import com.example.data.model.TransactionEntity
import com.example.data.model.UserEntity
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch

@Database(
    entities = [
        UserEntity::class,
        ExchangeRateEntity::class,
        MonitoredContactEntity::class,
        TransactionEntity::class
    ],
    version = 1,
    exportSchema = false
)
abstract class AppDatabase : RoomDatabase() {

    abstract fun userDao(): UserDao
    abstract fun exchangeRateDao(): ExchangeRateDao
    abstract fun monitoredContactDao(): MonitoredContactDao
    abstract fun transactionDao(): TransactionDao

    companion object {
        @Volatile
        private var INSTANCE: AppDatabase? = null

        fun getDatabase(context: Context, scope: CoroutineScope): AppDatabase {
            return INSTANCE ?: synchronized(this) {
                val instance = Room.databaseBuilder(
                    context.applicationContext,
                    AppDatabase::class.java,
                    "notification_manager_database.db"
                )
                    .addCallback(AppDatabaseCallback(scope))
                    .build()
                INSTANCE = instance
                instance
            }
        }
    }

    private class AppDatabaseCallback(
        private val scope: CoroutineScope
    ) : RoomDatabase.Callback() {
        override fun onCreate(db: SupportSQLiteDatabase) {
            super.onCreate(db)
            INSTANCE?.let { database ->
                scope.launch(Dispatchers.IO) {
                    populateInitialData(
                        database.userDao(),
                        database.exchangeRateDao(),
                        database.monitoredContactDao(),
                        database.transactionDao()
                    )
                }
            }
        }

        suspend fun populateInitialData(
            userDao: UserDao,
            exchangeRateDao: ExchangeRateDao,
            monitoredContactDao: MonitoredContactDao,
            transactionDao: TransactionDao
        ) {
            // 1. Default Admin & Cashiers
            val admin = UserEntity(
                username = "الإدارة",
                password = "1234",
                isAdmin = true,
                canManageUsers = true,
                canManageContacts = true,
                canManageExchangeRates = true,
                canDelete = true,
                canPost = true,
                canEdit = true,
                canTransferDeposit = true,
                canViewAllBoxes = true
            )
            val adminId = userDao.insertUser(admin)

            val cashier1 = UserEntity(
                username = "كاشير 1",
                password = "123",
                isAdmin = false,
                canManageUsers = false,
                canManageContacts = true,
                canManageExchangeRates = false,
                canDelete = false,
                canPost = true,
                canEdit = true,
                canTransferDeposit = false,
                canViewAllBoxes = false
            )
            val cashier1Id = userDao.insertUser(cashier1)

            // 2. Initial Exchange Rates
            exchangeRateDao.insertAll(
                listOf(
                    ExchangeRateEntity("YER", "ريال يمني", "ر.ي", 1.0),
                    ExchangeRateEntity("SAR", "ريال سعودي", "ر.س", 430.0),
                    ExchangeRateEntity("USD", "دولار أمريكي", "$", 1620.0)
                )
            )

            // 3. Monitored Banks & Entities
            monitoredContactDao.insertAll(
                listOf(
                    MonitoredContactEntity(name = "بنك الكريمي (Kuraimi)", phoneNumberOrSender = "KuraimiPay"),
                    MonitoredContactEntity(name = "محفظة جوالي (Jawali)", phoneNumberOrSender = "Jawali"),
                    MonitoredContactEntity(name = "بنك التضامن (Tadhamon)", phoneNumberOrSender = "TadhamonPay"),
                    MonitoredContactEntity(name = "ون كاش (OneCash)", phoneNumberOrSender = "OneCash"),
                    MonitoredContactEntity(name = "النجم للحوالات (Al-Najm)", phoneNumberOrSender = "AlNajm"),
                    MonitoredContactEntity(name = "بنك الأمل (Al-Amal)", phoneNumberOrSender = "AlAmal")
                )
            )

            // 4. Sample Transactions
            transactionDao.insertAll(
                listOf(
                    TransactionEntity(
                        type = "DEPOSIT",
                        originalAmount = 50000.0,
                        originalCurrency = "YER",
                        exchangeRateUsed = 1.0,
                        amountYer = 50000.0,
                        expenseVoucherAmountYer = 0.0,
                        sourceName = "بنك الكريمي",
                        senderNumber = "KuraimiPay",
                        rawMessage = "تم إيداع مبلغ 50000 ر.ي إلى حسابك بنجاح. المرجع 987123",
                        invoiceNumbers = "INV-1001, INV-1002",
                        hasData = true,
                        isPosted = false,
                        createdByUserId = adminId,
                        createdByUsername = "الإدارة",
                        notes = "إيداع مبيعات الصباح",
                        timestamp = System.currentTimeMillis() - 3600000
                    ),
                    TransactionEntity(
                        type = "DEPOSIT",
                        originalAmount = 200.0,
                        originalCurrency = "SAR",
                        exchangeRateUsed = 430.0,
                        amountYer = 86000.0,
                        expenseVoucherAmountYer = 0.0,
                        sourceName = "محفظة جوالي",
                        senderNumber = "Jawali",
                        rawMessage = "استلمت حوالة بمبلغ 200 ر.س من العميل أحمد. الرقم المرجعي 55432",
                        invoiceNumbers = "INV-1005",
                        hasData = true,
                        isPosted = false,
                        createdByUserId = cashier1Id,
                        createdByUsername = "كاشير 1",
                        notes = "مصارفة آلية: 200 ر.س × 430 = 86,000 ر.ي",
                        timestamp = System.currentTimeMillis() - 7200000
                    ),
                    TransactionEntity(
                        type = "CHARITY",
                        originalAmount = 100.0,
                        originalCurrency = "YER",
                        exchangeRateUsed = 1.0,
                        amountYer = -100.0,
                        expenseVoucherAmountYer = 0.0,
                        sourceName = "صدقة مباركة",
                        senderNumber = "",
                        rawMessage = "﴿وَمَا أَنفَقْتُم مِّن شَيْءٍ فَهُوَ يُخْلِفُهُ﴾",
                        invoiceNumbers = "صدقة",
                        hasData = true,
                        isPosted = false,
                        createdByUserId = cashier1Id,
                        createdByUsername = "كاشير 1",
                        notes = "تقبل الله صدقاتكم",
                        timestamp = System.currentTimeMillis() - 1800000
                    ),
                    TransactionEntity(
                        type = "DEPOSIT",
                        originalAmount = 35000.0,
                        originalCurrency = "YER",
                        exchangeRateUsed = 1.0,
                        amountYer = 35000.0,
                        expenseVoucherAmountYer = 0.0,
                        sourceName = "ون كاش",
                        senderNumber = "OneCash",
                        rawMessage = "تم تحويل مبلغ 35000 YR إلى محفظتك بنجاح.",
                        invoiceNumbers = "",
                        hasData = false,
                        isPosted = false,
                        createdByUserId = 0L,
                        createdByUsername = "بدون مستخدم",
                        notes = "مؤرشف بدون بيانات - بانتظار استكمال رقم الفاتورة",
                        timestamp = System.currentTimeMillis() - 900000
                    )
                )
            )
        }
    }
}
