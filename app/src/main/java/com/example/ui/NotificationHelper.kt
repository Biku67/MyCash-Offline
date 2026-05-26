package com.example.ui

import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.os.Build
import androidx.core.app.NotificationCompat
import com.example.MainActivity

class NotificationHelper(private val context: Context) {

    companion object {
        const val CHANNEL_ID = "mycash_notifications"
        const val CHANNEL_NAME = "MyCash Notifications"
        const val CHANNEL_DESC = "Notifications for MyCash transactions, updates, and sync actions"
        const val NOTIFICATION_ID_BASE = 1000
    }

    init {
        createNotificationChannel()
    }

    private fun createNotificationChannel() {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            val importance = NotificationManager.IMPORTANCE_DEFAULT
            val channel = NotificationChannel(CHANNEL_ID, CHANNEL_NAME, importance).apply {
                description = CHANNEL_DESC
            }
            val notificationManager = context.getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager
            notificationManager.createNotificationChannel(channel)
        }
    }

    fun fireNotification(title: String, message: String, notificationId: Int = NOTIFICATION_ID_BASE) {
        val intent = Intent(context, MainActivity::class.java).apply {
            flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TASK
        }
        val pendingIntentFlags = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.M) {
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        } else {
            PendingIntent.FLAG_UPDATE_CURRENT
        }
        val pendingIntent = PendingIntent.getActivity(context, 0, intent, pendingIntentFlags)

        val builder = NotificationCompat.Builder(context, CHANNEL_ID)
            .setSmallIcon(android.R.drawable.ic_dialog_info) // Safe system-level resource
            .setContentTitle(title)
            .setContentText(message)
            .setStyle(NotificationCompat.BigTextStyle().bigText(message))
            .setPriority(NotificationCompat.PRIORITY_DEFAULT)
            .setContentIntent(pendingIntent)
            .setAutoCancel(true)

        val notificationManager = context.getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager
        notificationManager.notify(notificationId, builder.build())
    }

    // 1. Content Availability Notification Trigger
    fun notifyNewStudentRegistered(studentName: String, nis: String) {
        fireNotification(
            title = "👥 Anggota Kelas Baru",
            message = "$studentName (NIS: $nis) sukses terdaftar di kas XI-RPL 1.",
            notificationId = NOTIFICATION_ID_BASE + 1
        )
    }

    fun notifyNewExpense(title: String, amount: Double) {
        val formattedAmount = String.format("%,.0f", amount)
        fireNotification(
            title = "💸 Pengeluaran Kas Baru",
            message = "Pengeluaran baru: \"$title\" sebesar Rp $formattedAmount berhasil dicatat.",
            notificationId = NOTIFICATION_ID_BASE + 2
        )
    }

    // 2. Sync Completed Notification Trigger
    fun notifySyncCompleted(itemsCount: Int) {
        fireNotification(
            title = "🔄 Sinkronisasi Selesai",
            message = "Offline Mode: Berhasil mengunggah $itemsCount baris perubahan data lokal ke Cloud Server.",
            notificationId = NOTIFICATION_ID_BASE + 3
        )
    }

    // 3. Payment Receipt Notification Trigger
    fun notifyPaymentReceived(studentName: String, month: String, amount: Double) {
        val formattedAmount = String.format("%,.0f", amount)
        fireNotification(
            title = "✅ Slip Pembayaran Kas",
            message = "Diterima pembayaran iuran $month dari $studentName sebesar Rp $formattedAmount.",
            notificationId = NOTIFICATION_ID_BASE + 4
        )
    }

    // 4. Personalized Financial Recommendations Notification Trigger
    fun notifyRecommendation(tip: String) {
        fireNotification(
            title = "💡 Tips Kas MyCash",
            message = tip,
            notificationId = NOTIFICATION_ID_BASE + 5
        )
    }
}
