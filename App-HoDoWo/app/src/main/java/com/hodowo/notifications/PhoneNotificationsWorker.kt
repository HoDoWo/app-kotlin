package com.hodowo.notifications

import android.content.Context
import androidx.work.Constraints
import androidx.work.CoroutineWorker
import androidx.work.ExistingPeriodicWorkPolicy
import androidx.work.ExistingWorkPolicy
import androidx.work.NetworkType
import androidx.work.OneTimeWorkRequestBuilder
import androidx.work.PeriodicWorkRequestBuilder
import androidx.work.WorkManager
import androidx.work.WorkerParameters
import com.hodowo.BuildConfig
import com.google.firebase.FirebaseException
import com.google.firebase.auth.FirebaseAuth
import com.hodowo.data.await
import com.hodowo.data.PrefsRecentSearches
import com.hodowo.data.RemoteNotificationsService
import com.hodowo.data.offPeakCountry
import java.io.IOException
import java.util.concurrent.TimeUnit

/**
 * Every hour (and when the app starts) asks the backend for the user's notifications and
 * shows the new ones in the phone's bar; the energy advice is updated in place with the
 * hour. Signed out, offline or without permission it does nothing.
 */
class PhoneNotificationsWorker(context: Context, params: WorkerParameters) : CoroutineWorker(context, params) {

    override suspend fun doWork(): Result {
        val backendUrl = BuildConfig.BACKEND_URL
        val notifier = PhoneNotifier(applicationContext)
        if (backendUrl.isBlank() || !notifier.canPost()) return Result.success()
        val prefs = applicationContext.getSharedPreferences(PREFS, Context.MODE_PRIVATE)
        val searches = PrefsRecentSearches(
            applicationContext.getSharedPreferences(PrefsRecentSearches.PREFS, Context.MODE_PRIVATE)
        )
        val service = RemoteNotificationsService(backendUrl, ::signedInToken)
        val notifications = try {
            service.phoneNotifications(offPeakCountry(), searches.recent())
        } catch (e: IOException) {
            // Offline or the backend is down: the next hour tries again.
            return Result.retry()
        }
        val shown = prefs.getStringSet(KEY_SHOWN, emptySet()).orEmpty()
        val notices = PhoneNotificationPlan.plan(notifications, shown)
        notifier.createChannels()
        notifier.post(notices)
        prefs.edit().putStringSet(KEY_SHOWN, PhoneNotificationPlan.remember(shown, notices, notifications)).apply()
        return Result.success()
    }

    /**
     * The token of the signed-in user, or null (then nothing is fetched). Unlike
     * FirebaseTokenProvider it never signs in anonymously: a background job must not
     * create accounts.
     */
    private suspend fun signedInToken(): String? {
        val user = FirebaseAuth.getInstance().currentUser?.takeIf { !it.isAnonymous } ?: return null
        return try {
            user.getIdToken(false).await().token
        } catch (e: FirebaseException) {
            throw IOException("No token for the notifications", e)
        }
    }

    companion object {
        private const val PREFS = "phone_notifications"
        private const val KEY_SHOWN = "shown"
        private const val PERIODIC = "phone-notifications"
        private const val NOW = "phone-notifications-now"
        private const val HOURS = 1L

        private val online = Constraints.Builder().setRequiredNetworkType(NetworkType.CONNECTED).build()

        /** Every hour while the app is installed; a second call keeps the schedule already there. */
        fun schedule(context: Context) {
            val work = WorkManager.getInstance(context)
            work.enqueueUniquePeriodicWork(
                PERIODIC,
                ExistingPeriodicWorkPolicy.KEEP,
                PeriodicWorkRequestBuilder<PhoneNotificationsWorker>(HOURS, TimeUnit.HOURS).setConstraints(online).build()
            )
            // Right away too, so the first notifications do not wait an hour.
            work.enqueueUniqueWork(
                NOW,
                ExistingWorkPolicy.REPLACE,
                OneTimeWorkRequestBuilder<PhoneNotificationsWorker>().setConstraints(online).build()
            )
        }
    }
}
