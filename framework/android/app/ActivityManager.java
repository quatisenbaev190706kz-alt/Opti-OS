package android.app;

import java.util.ArrayList;
import java.util.List;

public class ActivityManager {
    public static final int MEMORY_CLASS = 128;

    public static class MemoryInfo implements android.os.Parcelable {
        public long availMem, totalMem, threshold;
        public boolean lowMemory;
    }

    public static class RunningAppProcessInfo implements android.os.Parcelable {
        public static final int IMPORTANCE_FOREGROUND = 100, IMPORTANCE_VISIBLE = 200, IMPORTANCE_SERVICE = 300, IMPORTANCE_BACKGROUND = 400;

        public String processName;
        public int pid, uid, importance = IMPORTANCE_FOREGROUND, importanceReasonCode;
        public String[] pkgList;
    }

    public static class RunningServiceInfo implements android.os.Parcelable {
        public android.content.ComponentName service;
        public int pid;
        public boolean started = true, foreground;
    }

    public static class RunningTaskInfo implements android.os.Parcelable {
        public android.content.ComponentName baseActivity, topActivity;
        public int id, numActivities, numRunning;
    }

    public static class TaskDescription implements android.os.Parcelable {
        private final String label;

        public TaskDescription() {
            this(null);
        }

        public TaskDescription(String label) {
            this.label = label;
        }

        public TaskDescription(String label, android.graphics.Bitmap icon) {
            this(label);
        }

        public TaskDescription(String label, android.graphics.Bitmap icon, int color) {
            this(label);
        }

        public String getLabel() {
            return label;
        }
    }

    public int getMemoryClass() {
        return MEMORY_CLASS;
    }

    public int getLargeMemoryClass() {
        return MEMORY_CLASS;
    }

    public boolean isLowRamDevice() {
        return false;
    }

    public void getMemoryInfo(MemoryInfo out) {
        Runtime r = Runtime.getRuntime();
        out.totalMem = r.maxMemory();
        out.availMem = r.maxMemory() - r.totalMemory() + r.freeMemory();
        out.threshold = r.maxMemory() / 8;
        out.lowMemory = out.availMem < out.threshold;
    }

    public List<RunningAppProcessInfo> getRunningAppProcesses() {
        RunningAppProcessInfo i = new RunningAppProcessInfo();
        i.processName = opti.Native.packageName();
        i.pkgList = new String[] {i.processName};
        i.pid = android.os.Process.myPid();
        i.uid = android.os.Process.myUid();
        List<RunningAppProcessInfo> l = new ArrayList<RunningAppProcessInfo>();
        l.add(i);
        return l;
    }

    public static void getMyMemoryState(RunningAppProcessInfo out) {
        out.importance = RunningAppProcessInfo.IMPORTANCE_FOREGROUND;
    }

    public List<RunningServiceInfo> getRunningServices(int most) {
        List<RunningServiceInfo> l = new ArrayList<RunningServiceInfo>();
        for (android.content.ComponentName c : opti.Host.services()) {
            RunningServiceInfo i = new RunningServiceInfo();
            i.service = c;
            i.pid = android.os.Process.myPid();
            l.add(i);
        }
        return l;
    }

    public List<RunningTaskInfo> getRunningTasks(int most) {
        RunningTaskInfo i = new RunningTaskInfo();
        i.topActivity = i.baseActivity = opti.Host.shown();
        List<RunningTaskInfo> l = new ArrayList<RunningTaskInfo>();
        if (i.topActivity != null) l.add(i);
        return l;
    }

    public android.content.pm.ConfigurationInfo getDeviceConfigurationInfo() {
        return new android.content.pm.ConfigurationInfo();
    }

    public int getLauncherLargeIconDensity() {
        return android.content.res.Resources.getSystem().getDisplayMetrics().densityDpi;
    }

    public int getLauncherLargeIconSize() {
        return opti.Theme.px(48);
    }

    public void killBackgroundProcesses(String pkg) {}

    public static boolean isUserAMonkey() {
        return false;
    }

    public static boolean isRunningInTestHarness() {
        return false;
    }

    public int getLockTaskModeState() {
        return 0;
    }

    public boolean clearApplicationUserData() {
        return false;
    }
}
