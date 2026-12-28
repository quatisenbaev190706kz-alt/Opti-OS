package opti;

import android.app.Service;
import android.content.BroadcastReceiver;
import android.content.ComponentName;
import android.content.ContentProvider;
import android.content.Intent;
import android.content.IntentFilter;
import android.content.ServiceConnection;
import android.content.pm.ProviderInfo;
import android.os.Bundle;
import android.os.Handler;
import android.os.IBinder;
import android.os.Looper;
import android.util.Log;
import java.util.ArrayList;
import java.util.Collections;
import java.util.Comparator;
import java.util.HashMap;

/** The services, receivers and providers of this app. They live as long as its process. */
public final class Parts {
    private static final class Bound {
        IBinder binder;
        boolean rebind;
        final ArrayList<ServiceConnection> to = new ArrayList<ServiceConnection>();
        Intent intent;
    }

    private static final class Running {
        String name;
        Service service;
        boolean started;
        int last;
        final ArrayList<Bound> bound = new ArrayList<Bound>();
    }

    private static final class Link {
        Object owner;
        ServiceConnection to;
        Running at;
        Bound by;
    }

    private static final class Listener {
        Object owner;
        BroadcastReceiver receiver;
        IntentFilter filter;
        Handler handler;
    }

    private static final Handler handler = new Handler(Looper.getMainLooper());
    private static final HashMap<String, Running> services = new HashMap<String, Running>();
    private static final ArrayList<Link> links = new ArrayList<Link>();
    private static final ArrayList<Listener> listeners = new ArrayList<Listener>();
    private static final HashMap<String, ContentProvider> providers = new HashMap<String, ContentProvider>();

    private Parts() {}

    // --- services ---

    private static String find(Intent i) {
        if (i.getComponent() == null && i.getAction() == null) throw new IllegalArgumentException("Service Intent must be explicit: " + i);
        ArrayList<Packages.Match> l = Packages.match("service", i, false);
        return l.isEmpty() || !l.get(0).part.info.enabled ? null : l.get(0).part.name;
    }

    private static Running run(String name) {
        Running r = services.get(name);
        if (r != null) return r;
        r = new Running();
        r.name = name;
        r.service = (Service) Host.make(name);
        services.put(name, r);
        r.service.opti$attach(new Base(r.service), Host.app());
        r.service.onCreate();
        return r;
    }

    private static ComponentName component(String name) {
        return new ComponentName(Native.packageName(), name);
    }

    static ComponentName start(final Intent i) {
        final String name = find(i);
        if (name == null) {
            Log.w("ActivityManager", "Unable to start service " + i + ": not found");
            return null;
        }
        handler.post(new Runnable() {
            public void run() {
                Running r = Parts.run(name);
                r.started = true;
                r.last++;
                r.service.onStartCommand(i, 0, r.last);
            }
        });
        return component(name);
    }

    static boolean stop(Intent i) {
        Running r = services.get(find(i));
        if (r == null || !r.started) return false;
        r.started = false;
        end(r);
        return true;
    }

    /** From the service itself: only if nobody started it again since that number, unless it is negative. */
    public static boolean stopSelf(Service s, int id) {
        for (Running r : new ArrayList<Running>(services.values())) {
            if (r.service != s) continue;
            if (id >= 0 && id != r.last) return false;
            r.started = false;
            end(r);
            return true;
        }
        return false;
    }

    /** A service goes when it is not started and nobody is bound to it. */
    private static void end(final Running r) {
        handler.post(new Runnable() {
            public void run() {
                if (r.started || services.get(r.name) != r) return;
                for (Link l : links) if (l.at == r) return;
                services.remove(r.name);
                r.service.onDestroy();
                drop(r.service);
            }
        });
    }

    static boolean bind(final Object owner, final Intent i, final ServiceConnection c, final int flags) {
        final String name = find(i);
        if (name == null) return false;
        final Link l = new Link();
        l.owner = owner;
        l.to = c;
        links.add(l);
        handler.post(new Runnable() {
            public void run() {
                if (!links.contains(l)) return;
                if ((flags & 1) == 0 && !services.containsKey(name)) return;
                Running r = Parts.run(name);
                l.at = r;
                for (Bound b : r.bound) if (b.intent.filterEquals(i)) l.by = b;
                if (l.by == null) {
                    l.by = new Bound();
                    l.by.intent = i;
                    l.by.binder = r.service.onBind(i);
                    r.bound.add(l.by);
                } else if (l.by.to.isEmpty() && l.by.rebind) {
                    r.service.onRebind(i);
                }
                l.by.to.add(c);
                if (l.by.binder != null) c.onServiceConnected(component(name), l.by.binder);
                else c.onNullBinding(component(name));
            }
        });
        return true;
    }

    static void unbind(ServiceConnection c) {
        for (int i = 0; i < links.size(); i++) {
            if (links.get(i).to != c) continue;
            Link l = links.remove(i);
            if (l.by == null) return;
            l.by.to.remove(c);
            if (l.by.to.isEmpty()) l.by.rebind = l.at.service.onUnbind(l.by.intent);
            end(l.at);
            return;
        }
        throw new IllegalArgumentException("Service not registered: " + c);
    }

    public static IBinder peek(Intent i) {
        String n = find(i);
        Running r = n == null ? null : services.get(n);
        if (r != null) for (Bound b : r.bound) if (b.intent.filterEquals(i)) return b.binder;
        return null;
    }

    static ArrayList<String> running() {
        return new ArrayList<String>(services.keySet());
    }

    // --- receivers ---

    static Intent register(Object owner, BroadcastReceiver r, IntentFilter f, Handler h) {
        if (r != null) {
            Listener l = new Listener();
            l.owner = owner;
            l.receiver = r;
            l.filter = f;
            l.handler = h == null ? handler : h;
            synchronized (listeners) {
                listeners.add(l);
            }
        }
        return f != null && f.hasAction(Intent.ACTION_BATTERY_CHANGED) ? battery() : null;
    }

    /** This system does not know its battery yet: it is always full. */
    private static Intent battery() {
        return new Intent(Intent.ACTION_BATTERY_CHANGED).putExtra("level", 100).putExtra("scale", 100).putExtra("status", 5).putExtra("health", 2)
            .putExtra("plugged", 1).putExtra("present", true).putExtra("voltage", 4200).putExtra("temperature", 250).putExtra("technology", "Li-ion");
    }

    static void unregister(BroadcastReceiver r) {
        boolean any = false;
        synchronized (listeners) {
            for (int i = listeners.size() - 1; i >= 0; i--) {
                if (listeners.get(i).receiver != r) continue;
                listeners.remove(i);
                any = true;
            }
        }
        if (!any) throw new IllegalArgumentException("Receiver not registered: " + r);
    }

    /** What an activity or a service leaves behind when it ends. */
    static void drop(Object owner) {
        synchronized (listeners) {
            for (int i = listeners.size() - 1; i >= 0; i--) if (listeners.get(i).owner == owner) listeners.remove(i);
        }
        for (Link l : new ArrayList<Link>(links)) if (l.owner == owner) unbind(l.to);
    }

    static void send(final Intent i, final boolean ordered, BroadcastReceiver last, Handler h, int code, String data, Bundle extras) {
        final ArrayList<Listener> to = new ArrayList<Listener>();
        synchronized (listeners) {
            for (Listener l : listeners) {
                boolean own = i.getComponent() == null && (i.getPackage() == null || i.getPackage().equals(Native.packageName()));
                if (own && l.filter != null && l.filter.match(null, i, false, null) >= 0) to.add(l);
            }
        }
        for (final Packages.Match m : Packages.match("receiver", i, false)) {
            if (!m.part.info.enabled) continue;
            Listener l = new Listener();
            l.receiver = (BroadcastReceiver) Host.make(m.part.name);
            l.filter = m.filter < 0 ? new IntentFilter() : m.part.filters.get(m.filter);
            l.handler = handler;
            to.add(l);
        }
        if (ordered) {
            Collections.sort(to, new Comparator<Listener>() {
                public int compare(Listener a, Listener b) {
                    return Integer.compare(b.filter.getPriority(), a.filter.getPriority());
                }
            });
        }
        if (last != null) {
            Listener l = new Listener();
            l.receiver = last;
            l.handler = h == null ? handler : h;
            to.add(l);
        }
        if (!ordered) {
            for (Listener l : to) hand(l, i, new BroadcastReceiver.PendingResult(false, code, data, extras), null);
        } else if (!to.isEmpty()) {
            next(to, 0, i, code, data, extras, false, last != null);
        }
    }

    private static void next(final ArrayList<Listener> to, final int at, final Intent i, int code, String data, Bundle extras, boolean aborted, final boolean end) {
        // Whoever comes last hears of it even so.
        final int n = aborted ? end ? to.size() - 1 : to.size() : at;
        if (n >= to.size()) return;
        final BroadcastReceiver.PendingResult r = new BroadcastReceiver.PendingResult(true, code, data, extras);
        hand(to.get(n), i, r, new Runnable() {
            public void run() {
                next(to, n + 1, i, r.getResultCode(), r.getResultData(), r.getResultExtras(false), r.getAbortBroadcast(), end);
            }
        });
    }

    private static void hand(final Listener l, final Intent i, final BroadcastReceiver.PendingResult r, final Runnable then) {
        l.handler.post(new Runnable() {
            public void run() {
                synchronized (listeners) {
                    // It may be gone by now.
                    if (l.owner != null && !listeners.contains(l)) {
                        if (then != null) then.run();
                        return;
                    }
                }
                if (then != null) r.opti$then(then);
                l.receiver.opti$receive(Host.app(), new Intent(i), r);
            }
        });
    }

    // --- providers ---

    /** Before Application.onCreate. */
    static void providers() {
        ArrayList<Packages.Part> l = Packages.parts("provider");
        Collections.sort(l, new Comparator<Packages.Part>() {
            public int compare(Packages.Part a, Packages.Part b) {
                return Integer.compare(((ProviderInfo) b.info).initOrder, ((ProviderInfo) a.info).initOrder);
            }
        });
        for (Packages.Part p : l) {
            ProviderInfo i = (ProviderInfo) p.info;
            if (!i.enabled || i.authority == null) continue;
            ContentProvider c = (ContentProvider) Host.make(p.name);
            for (String a : i.authority.split(";")) providers.put(a, c);
            c.attachInfo(Host.app(), i);
        }
    }

    /** Null if this app has none of that name. */
    public static ContentProvider provider(String authority) {
        return authority == null ? null : providers.get(authority.substring(authority.indexOf('@') + 1));
    }
}
