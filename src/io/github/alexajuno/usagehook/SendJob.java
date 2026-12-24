package io.github.alexajuno.usagehook;

import android.app.job.JobInfo;
import android.app.job.JobParameters;
import android.app.job.JobScheduler;
import android.app.job.JobService;
import android.content.ComponentName;
import android.content.Context;
import java.util.concurrent.TimeUnit;

public final class SendJob extends JobService {
  private static final int ID = 1;

  static void schedule(Context context) {
    Config config = Config.of(context);
    JobScheduler jobs = context.getSystemService(JobScheduler.class);
    if (!config.hasAddress()) {
      jobs.cancel(ID);
      return;
    }
    JobInfo wanted = new JobInfo.Builder(ID, new ComponentName(context, SendJob.class))
        .setPeriodic(TimeUnit.MINUTES.toMillis(config.minutes))
        .setRequiredNetworkType(config.wifiOnly ? JobInfo.NETWORK_TYPE_UNMETERED : JobInfo.NETWORK_TYPE_ANY)
        .setPersisted(true)
        .build();
    if (!wanted.equals(jobs.getPendingJob(ID))) {
      jobs.schedule(wanted);
    }
  }

  @Override
  public boolean onStartJob(JobParameters job) {
    new Thread(() -> {
      Sender.send(this);
      jobFinished(job, false);
    }).start();
    return true;
  }

  @Override
  public boolean onStopJob(JobParameters job) {
    return false;
  }
}
