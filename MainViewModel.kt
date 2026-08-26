package com.example.ui

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.example.AppNotificationApplication
import com.example.bluetooth.BluetoothTeamManager
import com.example.bluetooth.BluetoothTeamState
import com.example.data.model.*
import com.example.util.*
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.*
import kotlinx.coroutines.launch

class MainViewModel(application: Application) : AndroidViewModel(application) {

    private val repository = (application as AppNotificationApplication).repository
    val bluetoothManager = BluetoothTeamManager(application, repository, viewModelScope)

    // Current Auth State
    private val _currentUser = MutableStateFlow<UserEntity?>(null)
    val currentUser: StateFlow<UserEntity?> = _currentUser.asStateFlow()

    private val _loginError = MutableStateFlow<String?>(null)
    val loginError: StateFlow<String?> = _loginError.asStateFlow()

    // Users list
    val allUsers: StateFlow<List<UserEntity>> = repository.allUsers
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    // Exchange Rates
    val exchangeRates: StateFlow<List<ExchangeRateEntity>> = repository.allRates
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    // Monitored Contacts
    val monitoredContacts: StateFlow<List<MonitoredContactEntity>> = repository.allContacts
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    // Transactions
    val allTransactions: StateFlow<List<TransactionEntity>> = repository.allTransactions
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val unassignedTransactions: StateFlow<List<TransactionEntity>> = repository.unassignedArchivedTransactions
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    // Bluetooth State
    val bluetoothState: StateFlow<BluetoothTeamState> = bluetoothManager.teamState

    // Incoming SMS Queue & Popup State
    val messageQueue: StateFlow<List<IncomingMessageQueueItem>> = IncomingSmsManager.messageQueue
    val activePopupMessage: StateFlow<IncomingMessageQueueItem?> = IncomingSmsManager.currentActiveMessage

    // Countdown timer for active popup (10 seconds)
    private val _popupSecondsRemaining = MutableStateFlow(10)
    val popupSecondsRemaining: StateFlow<Int> = _popupSecondsRemaining.asStateFlow()

    private val _isTimerPaused = MutableStateFlow(false)
    val isTimerPaused: StateFlow<Boolean> = _isTimerPaused.asStateFlow()

    private var countdownJob: Job? = null

    // Filter Criteria for Reports
    private val _reportFilter = MutableStateFlow(
        ReportFilterCriteria(
            fromTimestamp = System.currentTimeMillis() - (7 * 24 * 3600 * 1000L),
            toTimestamp = System.currentTimeMillis() + (24 * 3600 * 1000L)
        )
    )
    val reportFilter: StateFlow<ReportFilterCriteria> = _reportFilter.asStateFlow()

    // User Feedback Snackbars/Alerts
    private val _snackbarMessage = MutableStateFlow<String?>(null)
    val snackbarMessage: StateFlow<String?> = _snackbarMessage.asStateFlow()

    init {
        // Observe active popup message to start countdown timer
        viewModelScope.launch {
            activePopupMessage.collect { message ->
                if (message != null) {
                    startPopupCountdown()
                } else {
                    countdownJob?.cancel()
                }
            }
        }
    }

    fun showSnackbar(message: String) {
        _snackbarMessage.value = message
    }

    fun clearSnackbar() {
        _snackbarMessage.value = null
    }

    // --- Authentication ---
    fun login(user: UserEntity, pass: String): Boolean {
        if (user.password == pass) {
            _currentUser.value = user
            _loginError.value = null
            showSnackbar("مرحباً بك: ${user.username}")
            return true
        } else {
            _loginError.value = "كلمة المرور غير صحيحة!"
            return false
        }
    }

    fun logout() {
        _currentUser.value = null
        _loginError.value = null
    }

    fun createUser(
        username: String,
        password: String,
        isAdmin: Boolean,
        canManageUsers: Boolean,
        canManageContacts: Boolean,
        canManageExchangeRates: Boolean,
        canDelete: Boolean,
        canPost: Boolean,
        canEdit: Boolean,
        canTransferDeposit: Boolean,
        canViewAllBoxes: Boolean
    ) {
        viewModelScope.launch {
            val existing = repository.getUserByUsername(username)
            if (existing != null) {
                showSnackbar("اسم المستخدم موجود مسبقاً!")
                return@launch
            }
            val newUser = UserEntity(
                username = username,
                password = password,
                isAdmin = isAdmin,
                canManageUsers = canManageUsers,
                canManageContacts = canManageContacts,
                canManageExchangeRates = canManageExchangeRates,
                canDelete = canDelete,
                canPost = canPost,
                canEdit = canEdit,
                canTransferDeposit = canTransferDeposit,
                canViewAllBoxes = canViewAllBoxes
            )
            repository.insertUser(newUser)
            showSnackbar("تم إضافة المستخدم بنجاح")
        }
    }

    fun updateUser(user: UserEntity) {
        viewModelScope.launch {
            repository.updateUser(user)
            if (_currentUser.value?.id == user.id) {
                _currentUser.value = user
            }
            showSnackbar("تم حفظ تعديلات المستخدم والصلاحيات")
        }
    }

    fun changeUserPassword(userId: Long, newPass: String) {
        viewModelScope.launch {
            val user = repository.getUserById(userId)
            if (user != null) {
                val updated = user.copy(password = newPass)
                repository.updateUser(updated)
                if (_currentUser.value?.id == userId) {
                    _currentUser.value = updated
                }
                showSnackbar("تم تغيير كلمة المرور للمستخدم: ${user.username}")
            }
        }
    }

    fun deleteUser(user: UserEntity) {
        viewModelScope.launch {
            if (user.username == "الإدارة") {
                showSnackbar("لا يمكن حذف حساب الإدارة الرئيسي!")
                return@launch
            }
            repository.deleteUser(user)
            showSnackbar("تم حذف المستخدم: ${user.username}")
        }
    }

    // --- Exchange Rates ---
    fun updateExchangeRate(code: String, newRate: Double) {
        viewModelScope.launch {
            val current = repository.getRateByCode(code)
            if (current != null) {
                repository.updateRate(current.copy(rateToYer = newRate, updatedAt = System.currentTimeMillis()))
                showSnackbar("تم تحديث سعر صرف ${current.currencyNameArabic} إلى $newRate ر.ي")
            }
        }
    }

    // --- Monitored Contacts ---
    fun addMonitoredContact(name: String, numberOrSender: String, notes: String) {
        viewModelScope.launch {
            val contact = MonitoredContactEntity(
                name = name,
                phoneNumberOrSender = numberOrSender,
                notes = notes
            )
            repository.insertContact(contact)
            showSnackbar("تمت إضافة جهة المراقبة: $name")
        }
    }

    fun updateMonitoredContact(contact: MonitoredContactEntity) {
        viewModelScope.launch {
            repository.updateContact(contact)
            showSnackbar("تم تحديث بيانات الجهة المراقبة")
        }
    }

    fun deleteMonitoredContact(contact: MonitoredContactEntity) {
        viewModelScope.launch {
            repository.deleteContact(contact)
            showSnackbar("تم حذف الجهة المراقبة: ${contact.name}")
        }
    }

    // --- Popup Countdown & Intelligent Pause ---
    private fun startPopupCountdown() {
        countdownJob?.cancel()
        _popupSecondsRemaining.value = 10
        _isTimerPaused.value = false

        countdownJob = viewModelScope.launch {
            while (_popupSecondsRemaining.value > 0) {
                delay(1000)
                if (!_isTimerPaused.value) {
                    _popupSecondsRemaining.value -= 1
                }
            }
            if (!_isTimerPaused.value) {
                // Auto archive without data!
                autoArchiveCurrentMessage()
            }
        }
    }

    fun pauseCountdownTimer() {
        _isTimerPaused.value = true
    }

    fun resumeCountdownTimer() {
        _isTimerPaused.value = false
    }

    fun autoArchiveCurrentMessage() {
        val msg = activePopupMessage.value ?: return
        viewModelScope.launch {
            val tx = TransactionEntity(
                type = "DEPOSIT",
                originalAmount = msg.originalAmount,
                originalCurrency = msg.originalCurrency,
                exchangeRateUsed = msg.exchangeRateUsed,
                amountYer = msg.convertedAmountYer,
                expenseVoucherAmountYer = 0.0,
                sourceName = msg.parsedResult.sourceName,
                senderNumber = msg.parsedResult.senderAddress,
                rawMessage = msg.parsedResult.rawBody,
                invoiceNumbers = "",
                hasData = false, // مؤرشف بدون بيانات
                isPosted = false,
                createdByUserId = 0L,
                createdByUsername = "بدون مستخدم",
                notes = "مؤرشف آلياً لعدم إدخال الفاتورة خلال 10 ثوانٍ",
                timestamp = System.currentTimeMillis()
            )
            repository.insertTransaction(tx)
            showSnackbar("تمت الأرشفة التلقائية في قائمة (بدون بيانات)")
            IncomingSmsManager.dismissCurrentMessage()
        }
    }

    fun saveActiveMessageWithData(
        invoiceTags: List<String>,
        hasExpenseVoucher: Boolean,
        expenseAmount: Double,
        notes: String
    ) {
        val msg = activePopupMessage.value ?: return
        val user = _currentUser.value ?: return

        viewModelScope.launch {
            val tagsString = invoiceTags.joinToString(", ")
            val effectiveNetYer = msg.convertedAmountYer - (if (hasExpenseVoucher) expenseAmount else 0.0)

            val tx = TransactionEntity(
                type = "DEPOSIT",
                originalAmount = msg.originalAmount,
                originalCurrency = msg.originalCurrency,
                exchangeRateUsed = msg.exchangeRateUsed,
                amountYer = effectiveNetYer,
                expenseVoucherAmountYer = if (hasExpenseVoucher) expenseAmount else 0.0,
                sourceName = msg.parsedResult.sourceName,
                senderNumber = msg.parsedResult.senderAddress,
                rawMessage = msg.parsedResult.rawBody,
                invoiceNumbers = tagsString,
                hasData = tagsString.isNotBlank(),
                isPosted = false,
                createdByUserId = user.id,
                createdByUsername = user.username,
                notes = if (notes.isNotBlank()) notes else msg.exchangeNote,
                timestamp = System.currentTimeMillis()
            )
            repository.insertTransaction(tx)

            // If expense voucher is recorded, create a linked expense voucher transaction record
            if (hasExpenseVoucher && expenseAmount > 0) {
                val expenseTx = TransactionEntity(
                    type = "EXPENSE_VOUCHER",
                    originalAmount = expenseAmount,
                    originalCurrency = "YER",
                    exchangeRateUsed = 1.0,
                    amountYer = -expenseAmount,
                    expenseVoucherAmountYer = expenseAmount,
                    sourceName = "سند صرف (زبون)",
                    senderNumber = "",
                    rawMessage = "سند صرف عائد للزبون من إيداع ${msg.parsedResult.sourceName}",
                    invoiceNumbers = tagsString,
                    hasData = true,
                    isPosted = false,
                    createdByUserId = user.id,
                    createdByUsername = user.username,
                    notes = "سند صرف مرتجع للزبون من الفاتورة $tagsString",
                    timestamp = System.currentTimeMillis()
                )
                repository.insertTransaction(expenseTx)
            }

            showSnackbar("تم حفظ الإيداع وربطه بالمستخدم: ${user.username}")
            IncomingSmsManager.dismissCurrentMessage()
        }
    }

    // --- Manual Transaction Addition ---
    fun addManualTransaction(
        type: String,
        amount: Double,
        currency: String,
        sourceName: String,
        invoiceNumbers: String,
        expenseVoucherAmount: Double,
        notes: String
    ) {
        val user = _currentUser.value ?: return
        viewModelScope.launch {
            val sarRate = repository.getRateByCode("SAR")?.rateToYer ?: 430.0
            val usdRate = repository.getRateByCode("USD")?.rateToYer ?: 1620.0
            val rate = when (currency) {
                "SAR" -> sarRate
                "USD" -> usdRate
                else -> 1.0
            }

            val convertedYer = amount * rate
            val netYer = if (type == "DEPOSIT") {
                convertedYer - expenseVoucherAmount
            } else {
                -convertedYer
            }

            val tx = TransactionEntity(
                type = type,
                originalAmount = amount,
                originalCurrency = currency,
                exchangeRateUsed = rate,
                amountYer = netYer,
                expenseVoucherAmountYer = expenseVoucherAmount,
                sourceName = sourceName,
                senderNumber = "إدخال يدوي",
                rawMessage = "إدخال يدوي بواسطة ${user.username}",
                invoiceNumbers = invoiceNumbers,
                hasData = invoiceNumbers.isNotBlank(),
                isPosted = false,
                createdByUserId = user.id,
                createdByUsername = user.username,
                notes = notes,
                timestamp = System.currentTimeMillis()
            )
            repository.insertTransaction(tx)
            showSnackbar("تمت إضافة العملية بنجاح")
        }
    }

    // --- Charity (الصدقة المباركة) ---
    fun addCharity(amount: Double, customNote: String = "تقبل الله صدقاتكم") {
        val user = _currentUser.value ?: return
        viewModelScope.launch {
            val tx = TransactionEntity(
                type = "CHARITY",
                originalAmount = amount,
                originalCurrency = "YER",
                exchangeRateUsed = 1.0,
                amountYer = -amount,
                expenseVoucherAmountYer = 0.0,
                sourceName = "صدقة مباركة",
                senderNumber = "",
                rawMessage = "﴿وَمَا أَنفَقْتُم مِّن شَيْءٍ فَهُوَ يُخْلِفُهُ ۖ وَهُوَ خَيْرُ الرَّازِقِينَ﴾",
                invoiceNumbers = "صدقة",
                hasData = true,
                isPosted = false,
                createdByUserId = user.id,
                createdByUsername = user.username,
                notes = customNote,
                timestamp = System.currentTimeMillis()
            )
            repository.insertTransaction(tx)
            showSnackbar("تقبل الله صدقاتكم المباركة (${SmsParser.formatNumber(amount)} ر.ي)")
        }
    }

    // --- Claim & Complete Unassigned Transaction ---
    fun claimArchivedTransaction(transactionId: Long, invoiceNumbers: String) {
        val user = _currentUser.value ?: return
        viewModelScope.launch {
            repository.claimAndCompleteArchivedTransaction(
                id = transactionId,
                invoices = invoiceNumbers,
                userId = user.id,
                username = user.username
            )
            showSnackbar("تم استكمال بيانات الفاتورة وربط الإيداع بحسابك بنجاح")
        }
    }

    // --- Posting (ترحيل الإيداعات) ---
    fun togglePosting(transactionId: Long, currentPosted: Boolean) {
        val user = _currentUser.value ?: return
        if (currentPosted && !user.isAdmin) {
            showSnackbar("إلغاء الترحيل متاح فقط للإدارة!")
            return
        }
        if (!user.canPost) {
            showSnackbar("ليس لديك صلاحية الترحيل!")
            return
        }
        viewModelScope.launch {
            repository.setPostedStatus(transactionId, !currentPosted)
            val msg = if (!currentPosted) "تم ترحيل وقفل العملية بنجاح" else "تم إلغاء ترحيل العملية"
            showSnackbar(msg)
        }
    }

    // --- Transfer Deposit between Boxes (تحويل الصناديق للإدارة) ---
    fun transferDepositToUser(transactionId: Long, targetUser: UserEntity) {
        val currentUser = _currentUser.value ?: return
        if (!currentUser.canTransferDeposit && !currentUser.isAdmin) {
            showSnackbar("غير مصرح لك بنقل الإيداعات بين الصناديق!")
            return
        }
        viewModelScope.launch {
            repository.transferTransactionToUser(transactionId, targetUser.id, targetUser.username)
            showSnackbar("تم نقل الإيداع بنجاح إلى صندوق: ${targetUser.username}")
        }
    }

    // --- Edit & Delete Transactions ---
    fun editTransaction(transaction: TransactionEntity) {
        val user = _currentUser.value ?: return
        if (transaction.isPosted && !user.isAdmin) {
            showSnackbar("العملية مرحلة ومقفلة، التعديل متاح للإدارة فقط!")
            return
        }
        if (!user.canEdit) {
            showSnackbar("ليس لديك صلاحية التعديل!")
            return
        }
        viewModelScope.launch {
            repository.updateTransaction(transaction)
            showSnackbar("تم حفظ تعديلات العملية بنجاح")
        }
    }

    fun deleteTransaction(transaction: TransactionEntity) {
        val user = _currentUser.value ?: return
        if (!user.canDelete && !user.isAdmin) {
            showSnackbar("ليس لديك صلاحية الحذف!")
            return
        }
        viewModelScope.launch {
            repository.deleteTransaction(transaction)
            showSnackbar("تم حذف العملية بنجاح")
        }
    }

    // --- Report Filters ---
    fun updateReportFilter(newFilter: ReportFilterCriteria) {
        _reportFilter.value = newFilter
    }

    // --- Simulated SMS trigger for demonstration ---
    fun simulateIncomingSms(bankName: String, amount: Double, currency: String) {
        val symbol = when (currency) {
            "SAR" -> "ر.س"
            "USD" -> "$"
            else -> "ر.ي"
        }
        val ref = (100000..999999).random()
        val text = "إشعار تحويل وارد من $bankName: تم استلام مبلغ $amount $symbol بنجاح. المرجع: $ref"
        val parsed = ParsedSmsResult(
            amount = amount,
            currency = currency,
            currencySymbolArabic = symbol,
            sourceName = bankName,
            senderAddress = bankName,
            rawBody = text,
            referenceNumber = ref.toString(),
            timestamp = System.currentTimeMillis()
        )
        val sarRate = exchangeRates.value.find { it.currencyCode == "SAR" }?.rateToYer ?: 430.0
        val usdRate = exchangeRates.value.find { it.currencyCode == "USD" }?.rateToYer ?: 1620.0
        IncomingSmsManager.enqueueMessage(parsed, sarRate, usdRate)
        showSnackbar("وصل إشعار إيداع جديد من $bankName")
    }
}
