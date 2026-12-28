package android.app;

import android.content.Context;
import android.os.Bundle;
import android.view.Gravity;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.AdapterView;
import android.widget.FrameLayout;
import android.widget.ListAdapter;
import android.widget.ListView;
import android.widget.ProgressBar;
import android.widget.TextView;

public class ListFragment extends Fragment {
    private static final int WAIT = 0x00ff0001, LIST = 0x00ff0002, EMPTY = 0x00ff0003;

    private ListAdapter adapter;
    private ListView list;
    private boolean shown = true;

    public View onCreateView(LayoutInflater i, ViewGroup into, Bundle saved) {
        Context c = getActivity();
        FrameLayout all = new FrameLayout(c), box = new FrameLayout(c);
        ProgressBar wait = new ProgressBar(c);
        wait.setId(WAIT);
        wait.setVisibility(View.GONE);
        all.addView(wait, new FrameLayout.LayoutParams(ViewGroup.LayoutParams.WRAP_CONTENT, ViewGroup.LayoutParams.WRAP_CONTENT, Gravity.CENTER));
        box.setId(LIST);
        TextView empty = new TextView(c);
        empty.setId(EMPTY);
        empty.setGravity(Gravity.CENTER);
        empty.setVisibility(View.GONE);
        box.addView(empty);
        ListView l = new ListView(c);
        l.setId(android.R.id.list);
        box.addView(l);
        all.addView(box);
        return all;
    }

    public void onViewCreated(View v, Bundle saved) {
        super.onViewCreated(v, saved);
        ensure();
    }

    public void onDestroyView() {
        list = null;
        super.onDestroyView();
    }

    private void ensure() {
        if (list != null) return;
        View v = getView();
        if (v == null) throw new IllegalStateException("Content view not yet created");
        list = v instanceof ListView ? (ListView) v : (ListView) v.findViewById(android.R.id.list);
        if (list == null) throw new RuntimeException("Your content must have a ListView whose id attribute is 'android.R.id.list'");
        View empty = v.findViewById(android.R.id.empty);
        if (empty != null) list.setEmptyView(empty);
        list.setOnItemClickListener(new AdapterView.OnItemClickListener() {
            public void onItemClick(AdapterView<?> p, View v, int i, long id) {
                onListItemClick((ListView) p, v, i, id);
            }
        });
        if (adapter != null) list.setAdapter(adapter);
        else if (v.findViewById(WAIT) != null) show(false);
    }

    public void onListItemClick(ListView l, View v, int i, long id) {}

    public void setListAdapter(ListAdapter a) {
        boolean first = adapter == null;
        adapter = a;
        if (list == null) return;
        list.setAdapter(a);
        if (!shown && first) show(true);
    }

    public void setSelection(int i) {
        ensure();
        list.setSelection(i);
    }

    public int getSelectedItemPosition() {
        ensure();
        return list.getSelectedItemPosition();
    }

    public long getSelectedItemId() {
        ensure();
        return list.getSelectedItemId();
    }

    public ListView getListView() {
        ensure();
        return list;
    }

    public void setEmptyText(CharSequence s) {
        ensure();
        TextView t = (TextView) getView().findViewById(EMPTY);
        if (t == null) throw new IllegalStateException("Can't be used with a custom content view");
        t.setText(s);
        list.setEmptyView(t);
    }

    private void show(boolean on) {
        shown = on;
        View w = getView().findViewById(WAIT), l = getView().findViewById(LIST);
        if (w == null) throw new IllegalStateException("Can't be used with a custom content view");
        w.setVisibility(on ? View.GONE : View.VISIBLE);
        l.setVisibility(on ? View.VISIBLE : View.GONE);
    }

    public void setListShown(boolean on) {
        ensure();
        show(on);
    }

    public void setListShownNoAnimation(boolean on) {
        setListShown(on);
    }

    public ListAdapter getListAdapter() {
        return adapter;
    }
}
