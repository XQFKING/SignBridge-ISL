package com.signbridge.isl;

/** Bounded sampling for one isolated gesture, suitable for offline phone processing. */
public final class VideoTestPlan {
    private VideoTestPlan(){}
    public static long[] timestampsUs(long durationMs){
        if(durationMs<1000||durationMs>10000)
            throw new IllegalArgumentException("Choose a 1–10 second video showing just one sign.");
        int count=(int)((durationMs+99)/100);
        long[] times=new long[count];
        for(int i=0;i<count;i++)times[i]=100000L*i;
        return times;
    }
}
