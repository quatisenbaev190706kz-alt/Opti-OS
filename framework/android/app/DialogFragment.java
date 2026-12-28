package android.app;

import android.content.Context;
import android.content.DialogInterface;
import android.os.Bundle;
import android.view.LayoutInflater;
import android.view.View;
import android.view.Window;

public class DialogFragment extends Fragment implements DialogInterface.OnCancelListener, DialogInterface.OnDismissListener {
    public static final int STYLE_NORMAL = 0, STYLE_NO_TITLE = 1, STYLE_NO_FRAME = 2, STYLE_NO_INPUT = 3;

    private int style, theme, entry = -1;
    private boolean cancelable = true, shows = true, gone, viewGone;
    private Dialog dialog;

    public void setStyle(int style, int theme) {
        this.style = style;
        if (style == STYLE_NO_FRAME || style == STYLE_NO_INPUT) this.theme = android.R.style.Theme_DeviceDefault_Dialog_NoActionBar;
        if (theme != 0) this.theme = theme;
    }

    public void show(FragmentManager m, String tag) {
        show(m.beginTransaction(), tag);
    }

    public int show(FragmentTransaction t, String tag) {
        gone = viewGone = false;
        t.add(this, tag);
        return entry = t.commit();
    }

    public void dismiss() {
        dismiss(false);
    }

    public void dismissAllowingStateLoss() {
        dismiss(true);
    }

    private void dismiss(boolean lossy) {
        if (gone) return;
        gone = true;
        if (dialog != null) dialog.dismiss();
        viewGone = true;
        if (manager == null) return;
        if (entry >= 0) {
            manager.popBackStack(entry, FragmentManager.POP_BACK_STACK_INCLUSIVE);
            entry = -1;
            return;
        }
        FragmentTransaction t = manager.beginTransaction().remove(this);
        if (lossy) t.commitAllowingStateLoss();
        else t.commit();
    }

    public Dialog getDialog() {
        return dialog;
    }

    public int getTheme() {
        return theme;
    }

    public void setCancelable(boolean on) {
        cancelable = on;
        if (dialog != null) dialog.setCancelable(on);
    }

    public boolean isCancelable() {
        return cancelable;
    }

    public void setShowsDialog(boolean on) {
        shows = on;
    }

    public boolean getShowsDialog() {
        return shows;
    }

    public void onCreate(Bundle saved) {
        super.onCreate(saved);
        // In a container it is a fragment like any other.
        shows = container == 0;
        if (saved == null) return;
        style = saved.getInt("android:style", STYLE_NORMAL);
        theme = saved.getInt("android:theme", 0);
        cancelable = saved.getBoolean("android:cancelable", true);
        shows = saved.getBoolean("android:showsDialog", shows);
        entry = saved.getInt("android:backStackId", -1);
    }

    public LayoutInflater onGetLayoutInflater(Bundle saved) {
        if (!shows) return super.onGetLayoutInflater(saved);
        if (dialog == null) {
            dialog = onCreateDialog(saved);
            if (dialog != null && style != STYLE_NORMAL) dialog.requestWindowFeature(Window.FEATURE_NO_TITLE);
        }
        Context c = dialog == null ? activity : dialog.getContext();
        return activity.getLayoutInflater().cloneInContext(c);
    }

    public Dialog onCreateDialog(Bundle saved) {
        return new Dialog(activity, getTheme());
    }

    public void onCancel(DialogInterface d) {}

    public void onDismiss(DialogInterface d) {
        // Not when the view goes with the activity.
        if (!viewGone) dismiss(true);
    }

    public void onActivityCreated(Bundle saved) {
        super.onActivityCreated(saved);
        if (!shows || dialog == null) return;
        View v = getView();
        if (v != null) {
            if (v.getParent() != null) throw new IllegalStateException("DialogFragment can not be attached to a container view");
            dialog.setContentView(v);
        }
        dialog.setOwnerActivity(activity);
        dialog.setCancelable(cancelable);
        dialog.setOnCancelListener(this);
        dialog.setOnDismissListener(this);
        Bundle b = saved == null ? null : saved.getBundle("android:savedDialogState");
        if (b != null) dialog.onRestoreInstanceState(b);
    }

    public void onStart() {
        super.onStart();
        if (dialog == null) return;
        viewGone = false;
        dialog.show();
    }

    public void onStop() {
        super.onStop();
        if (dialog != null) dialog.hide();
    }

    public void onDestroyView() {
        super.onDestroyView();
        if (dialog == null) return;
        viewGone = true;
        dialog.dismiss();
        dialog = null;
    }

    public void onDetach() {
        super.onDetach();
        gone = true;
    }

    public void onAttach(Activity a) {
        super.onAttach(a);
        gone = false;
    }

    public void onSaveInstanceState(Bundle out) {
        super.onSaveInstanceState(out);
        if (dialog != null) out.putBundle("android:savedDialogState", dialog.onSaveInstanceState());
        out.putInt("android:style", style);
        out.putInt("android:theme", theme);
        out.putBoolean("android:cancelable", cancelable);
        out.putBoolean("android:showsDialog", shows);
        out.putInt("android:backStackId", entry);
    }
}
