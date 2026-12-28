package android.graphics.drawable;

import java.util.ArrayList;

public class LevelListDrawable extends DrawableContainer {
    private final ArrayList<int[]> levels = new ArrayList<int[]>();

    public void addLevel(int low, int high, Drawable d) {
        if (d == null) return;
        levels.add(new int[] {low, high});
        add(d);
        onLevelChange(getLevel());
    }

    protected boolean onLevelChange(int l) {
        int at = -1;
        for (int i = 0; i < levels.size() && at < 0; i++) if (l >= levels.get(i)[0] && l <= levels.get(i)[1]) at = i;
        return selectDrawable(at) | super.onLevelChange(l);
    }
}
