package android.app;

import android.view.View;
import android.widget.AdapterView;
import android.widget.ListAdapter;
import android.widget.ListView;

public class ListActivity extends Activity {
    protected ListAdapter mAdapter;
    protected ListView mList;

    protected void onListItemClick(ListView l, View v, int i, long id) {}

    public void onContentChanged() {
        super.onContentChanged();
        View empty = findViewById(android.R.id.empty);
        mList = (ListView) findViewById(android.R.id.list);
        if (mList == null) throw new RuntimeException("Your content must have a ListView whose id attribute is 'android.R.id.list'");
        if (empty != null) mList.setEmptyView(empty);
        mList.setOnItemClickListener(new AdapterView.OnItemClickListener() {
            public void onItemClick(AdapterView<?> p, View v, int i, long id) {
                onListItemClick((ListView) p, v, i, id);
            }
        });
        if (mAdapter != null) mList.setAdapter(mAdapter);
    }

    private void ensure() {
        if (mList == null) setContentView(android.R.layout.list_content);
    }

    public void setListAdapter(ListAdapter a) {
        ensure();
        mAdapter = a;
        mList.setAdapter(a);
    }

    public void setSelection(int i) {
        mList.setSelection(i);
    }

    public int getSelectedItemPosition() {
        return mList.getSelectedItemPosition();
    }

    public long getSelectedItemId() {
        return mList.getSelectedItemId();
    }

    public ListView getListView() {
        ensure();
        return mList;
    }

    public ListAdapter getListAdapter() {
        return mAdapter;
    }
}
