package android.transition;

import android.content.Context;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;

public final class Scene {
    private final ViewGroup root;
    private final Context context;
    private final int layout;
    private final View view;
    private Runnable enter, exit;

    public Scene(ViewGroup root) {
        this(root, null, 0, null);
    }

    public Scene(ViewGroup root, View v) {
        this(root, null, 0, v);
    }

    private Scene(ViewGroup root, Context c, int layout, View v) {
        this.root = root;
        context = c;
        this.layout = layout;
        view = v;
    }

    public static Scene getSceneForLayout(ViewGroup root, int layout, Context c) {
        return new Scene(root, c, layout, null);
    }

    public ViewGroup getSceneRoot() {
        return root;
    }

    public void enter() {
        if (layout != 0 || view != null) {
            root.removeAllViews();
            if (layout != 0) LayoutInflater.from(context).inflate(layout, root);
            else root.addView(view);
        }
        if (enter != null) enter.run();
    }

    public void exit() {
        if (exit != null) exit.run();
    }

    public void setEnterAction(Runnable r) {
        enter = r;
    }

    public void setExitAction(Runnable r) {
        exit = r;
    }
}
