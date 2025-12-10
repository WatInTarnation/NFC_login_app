package com.example.nfclogin

import android.accessibilityservice.AccessibilityService
import android.app.NotificationChannel
import android.app.NotificationManager
import android.content.Context
import android.content.Intent
import android.os.Build
import android.os.Bundle
import android.util.Log
import android.view.accessibility.AccessibilityEvent
import android.view.accessibility.AccessibilityNodeInfo
import androidx.core.app.NotificationCompat
import com.example.nfclogin.R

class NfcAccessibilityService : AccessibilityService() {

    private val CHANNEL_ID = "NfcAccessibilityServiceChannel"

    override fun onServiceConnected() {
        super.onServiceConnected()
        Log.i("NfcAccessibilityService", "Service connected.")
        createNotificationChannel()
        val notification = NotificationCompat.Builder(this, CHANNEL_ID)
            .setContentTitle("NFC Login Active")
            .setContentText("Ready to scan NFC tags.")
            .setSmallIcon(R.drawable.ic_launcher_foreground) 
            .build()

        startForeground(1, notification)
    }

    override fun onAccessibilityEvent(event: AccessibilityEvent?) {
        // Not used in this implementation
    }

    override fun onInterrupt() {
        Log.w("NfcAccessibilityService", "Service interrupted.")
    }

    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int {
        if (intent?.action == NfcTagReaderActivity.ACTION_PASTE_DATA) {
            val textToPaste = intent.getStringExtra(NfcTagReaderActivity.EXTRA_TEXT_DATA)
            if (!textToPaste.isNullOrEmpty()) {
                pasteText(textToPaste)
            }
        }
        return START_STICKY
    }

    private fun pasteText(text: String) {
        var inputField = rootInActiveWindow?.findFocus(AccessibilityNodeInfo.FOCUS_INPUT)

        if (inputField == null) {
            Log.i("NfcAccessibilityService", "No input field focused. Searching for one...")
            inputField = findEditableTextField(rootInActiveWindow)
            inputField?.performAction(AccessibilityNodeInfo.ACTION_FOCUS)
        }

        if (inputField != null) {
            Log.i("NfcAccessibilityService", "Pasting text into input field.")
            val arguments = Bundle()
            arguments.putCharSequence(AccessibilityNodeInfo.ACTION_ARGUMENT_SET_TEXT_CHARSEQUENCE, text)
            inputField.performAction(AccessibilityNodeInfo.ACTION_SET_TEXT, arguments)

            // Perform the 'Enter' action using the modern IME action
            inputField.performAction(AccessibilityNodeInfo.AccessibilityAction.ACTION_IME_ENTER.id)

        } else {
            Log.w("NfcAccessibilityService", "Could not find a focused or editable input field.")
        }
    }

    private fun findEditableTextField(node: AccessibilityNodeInfo?): AccessibilityNodeInfo? {
        if (node == null) return null

        if (node.isEditable && node.className == "android.widget.EditText") {
            return node
        }

        for (i in 0 until node.childCount) {
            val child = node.getChild(i)
            val found = findEditableTextField(child)
            if (found != null) {
                return found
            }
        }

        return null
    }

    private fun createNotificationChannel() {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            val name = "NFC Service Channel"
            val descriptionText = "Channel for the NFC Accessibility Service"
            val importance = NotificationManager.IMPORTANCE_DEFAULT
            val channel = NotificationChannel(CHANNEL_ID, name, importance).apply {
                description = descriptionText
            }
            val notificationManager: NotificationManager =
                getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager
            notificationManager.createNotificationChannel(channel)
        }
    }
}