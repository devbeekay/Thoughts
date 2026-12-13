package com.beekay.thoughts.receivers

import android.app.NotificationManager
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import com.beekay.thoughts.db.ThoughtDB
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch

class NotificationReceiver : BroadcastReceiver() {

    override fun onReceive(context: Context, intent: Intent) {
        val action = intent.action
        val tag = intent.getStringExtra("tag")
        val nId = intent.getIntExtra("id", -1)
        if (action == null || tag == null) return

        val reminderDao = ThoughtDB.getDatabase(context).reminderDAO
        val pending = goAsync()
        CoroutineScope(Dispatchers.IO).launch {
            try {
                reminderDao.markReminder(tag, if (action == "Mark as done") 1 else 0)
            } finally {
                pending.finish()
            }
        }
        if (nId != -1) {
            val nManager = context.getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager
            nManager.cancel(nId)
        }
    }
}
