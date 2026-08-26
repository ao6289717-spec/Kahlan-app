package com.example.receiver

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.provider.Telephony
import android.widget.Toast
import com.example.AppNotificationApplication
import com.example.util.IncomingSmsManager
import com.example.util.SmsParser
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch

class SmsReceiver : BroadcastReceiver() {

    override fun onReceive(context: Context, intent: Intent) {
        if (intent.action == Telephony.Sms.Intents.SMS_RECEIVED_ACTION) {
            val messages = Telephony.Sms.Intents.getMessagesFromIntent(intent)
            if (messages.isNullOrEmpty()) return

            val sender = messages[0].displayOriginatingAddress ?: ""
            val fullBody = messages.joinToString("") { it.displayMessageBody ?: "" }

            val parsed = SmsParser.parse(sender, fullBody)
            if (parsed.amount > 0) {
                val app = context.applicationContext as? AppNotificationApplication
                if (app != null) {
                    CoroutineScope(Dispatchers.IO).launch {
                        val sarRate = app.repository.getRateByCode("SAR")?.rateToYer ?: 430.0
                        val usdRate = app.repository.getRateByCode("USD")?.rateToYer ?: 1620.0

                        IncomingSmsManager.enqueueMessage(
                            parsed = parsed,
                            sarRate = sarRate,
                            usdRate = usdRate
                        )
                    }
                }
            }
        }
    }
}
