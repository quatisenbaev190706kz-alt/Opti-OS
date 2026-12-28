package android.app.job;

import java.util.ArrayList;
import java.util.List;

/** Takes no jobs yet: they would have to run without the app. */
public class JobScheduler {
    public static final int RESULT_FAILURE = 0, RESULT_SUCCESS = 1;

    public int schedule(JobInfo j) {
        return RESULT_FAILURE;
    }

    public void cancel(int id) {}
    public void cancelAll() {}

    public List<JobInfo> getAllPendingJobs() {
        return new ArrayList<JobInfo>();
    }
}
