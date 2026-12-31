package com.sync30.bot;

import android.app.job.*;
import android.content.*;

public final class UpdateJob extends JobService {
    static final int ID=531;
    private volatile boolean stopped;
    static void configure(Context c,boolean on){
        // An unavailable scheduler must never prevent foreground use or manual checks.
        try {
            schedule(c,on);
        } catch(SecurityException | IllegalStateException unavailable) {
            android.util.Log.w("CHKBot","Vérification périodique indisponible.");
        }
    }
    private static void schedule(Context c,boolean on) {
        JobScheduler js=(JobScheduler)c.getSystemService(JOB_SCHEDULER_SERVICE);
        if(js==null)return;
        if(!on){js.cancel(ID);return;}
        for(JobInfo ji:js.getAllPendingJobs())if(ji.getId()==ID)return;
        js.schedule(new JobInfo.Builder(ID,new ComponentName(c,UpdateJob.class))
             .setRequiredNetworkType(JobInfo.NETWORK_TYPE_ANY).setPeriodic(12L*3600000).build());
    }
    public boolean onStartJob(JobParameters p){
        stopped=false;
        new Thread(()->{
            boolean retry=false;
            try{
                SharedPreferences prefs=getSharedPreferences("bot",MODE_PRIVATE);
                if(prefs.getBoolean("auto",true)){
                    AppUpdater.Release r=AppUpdater.latest(BuildConfig.VERSION_NAME);
                    if(r!=null&&!stopped)prefs.edit().putString("job_version",r.version).apply();
                }
            }catch(Exception e){retry=true;}
            if(!stopped)jobFinished(p,retry);
        },"CHK-Update").start();return true;
    }
    public boolean onStopJob(JobParameters p){stopped=true;return true;}
}
