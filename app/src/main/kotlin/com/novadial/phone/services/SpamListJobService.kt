package com.novadial.phone.services

import android.app.job.JobInfo
import android.app.job.JobParameters
import android.app.job.JobScheduler
import android.app.job.JobService
import android.content.ComponentName
import android.content.Context
import com.novadial.phone.extensions.config
import com.novadial.phone.helpers.FtcReports
import org.fossify.commons.helpers.ensureBackgroundThread
import java.util.concurrent.TimeUnit

/**
 * Keeps the spam list up to date: once a day, and every hour while the first download is still
 * going (the FTC key allows about 1,000 requests an hour).
 */
class SpamListJobService : JobService() {
    override fun onStartJob(params: JobParameters): Boolean {
        val apiKey = config.ftcApiKey
        if (!config.spamWarnings || apiKey.isBlank()) return false
        ensureBackgroundThread {
            val result = FtcReports.update(this, apiKey)
            config.spamListLastResult = result.name
            if (result == FtcReports.Result.DONE || result == FtcReports.Result.MORE_TO_DO) {
                config.spamListUpdatedAt = System.currentTimeMillis()
            }
            if (result == FtcReports.Result.MORE_TO_DO || result == FtcReports.Result.RATE_LIMITED) {
                scheduleSoon(this)
            }
            jobFinished(params, false)
        }
        return true
    }

    override fun onStopJob(params: JobParameters) = true

    companion object {
        private const val DAILY_JOB_ID = 7301
        private const val SOON_JOB_ID = 7302
        private val SOON_DELAY_MS = TimeUnit.MINUTES.toMillis(65)

        /** Starts or stops the daily update to match the setting, and runs one now when starting. */
        fun sync(context: Context, runNow: Boolean = false) {
            val scheduler = context.getSystemService(JobScheduler::class.java)
            if (!context.config.spamWarnings || context.config.ftcApiKey.isBlank()) {
                scheduler.cancel(DAILY_JOB_ID)
                scheduler.cancel(SOON_JOB_ID)
                return
            }
            if (scheduler.getPendingJob(DAILY_JOB_ID) == null) {
                scheduler.schedule(
                    builder(context, DAILY_JOB_ID).setPeriodic(TimeUnit.DAYS.toMillis(1)).setPersisted(true).build()
                )
            }
            if (runNow) scheduler.schedule(builder(context, SOON_JOB_ID).build())
        }

        private fun scheduleSoon(context: Context) {
            context.getSystemService(JobScheduler::class.java)
                .schedule(builder(context, SOON_JOB_ID).setMinimumLatency(SOON_DELAY_MS).setPersisted(true).build())
        }

        private fun builder(context: Context, id: Int) =
            JobInfo.Builder(id, ComponentName(context, SpamListJobService::class.java))
                .setRequiredNetworkType(JobInfo.NETWORK_TYPE_ANY)
    }
}
