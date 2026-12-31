package dev.chainline

import android.app.job.JobInfo
import android.app.job.JobParameters
import android.app.job.JobScheduler
import android.app.job.JobService
import android.content.ComponentName
import android.content.Context
import android.os.PersistableBundle

// One-shot jobs provide a second route when the phone defers an alarm.
// Jobs and broadcast receivers both run on the main thread in the same process.
class ReminderJob : JobService() {
    companion object {
        fun queue(context: Context, id: Int, target: Long): Boolean {
            val scheduler = context.getSystemService(JobScheduler::class.java)
            val previous = scheduler.getPendingJob(id)
            if (previous != null && previous.isPersisted && previous.extras.getLong("target") == target) return true
            val window = Schedule.JobWindow(target, System.currentTimeMillis())
            val job = JobInfo.Builder(id, ComponentName(context, ReminderJob::class.java))
                .setExtras(PersistableBundle().apply { putLong("target", target) })
                .setPersisted(true)
                .setMinimumLatency(window.delay)
                .setOverrideDeadline(window.deadline)
                .build()
            return scheduler.schedule(job) == JobScheduler.RESULT_SUCCESS
        }
    }

    override fun onStartJob(params: JobParameters): Boolean {
        if (params.jobId in 0..5) Reminders.schedule(this)
        return false
    }

    override fun onStopJob(params: JobParameters) = false
}
