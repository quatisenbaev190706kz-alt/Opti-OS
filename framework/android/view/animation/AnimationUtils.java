package android.view.animation;

import android.content.Context;
import android.content.res.Resources;
import android.os.SystemClock;
import opti.Attrs;
import opti.Xml;

public class AnimationUtils {
    // android.R.anim
    private static final int FADE_IN = 0x10a0000, FADE_OUT = 0x10a0001, SLIDE_IN_LEFT = 0x10a0002, SLIDE_OUT_RIGHT = 0x10a0003;

    public static long currentAnimationTimeMillis() {
        return SystemClock.uptimeMillis();
    }

    private static Xml load(Context c, int id) {
        Xml x = Xml.load(id, c.getTheme().opti$id());
        if (x == null) throw new Resources.NotFoundException("Can't load animation resource ID #0x" + Integer.toHexString(id));
        return x;
    }

    public static Animation loadAnimation(Context c, int id) throws Resources.NotFoundException {
        if (id == FADE_IN || id == FADE_OUT) {
            Animation a = id == FADE_IN ? new AlphaAnimation(0, 1) : new AlphaAnimation(1, 0);
            a.setDuration(id == FADE_IN ? 200 : 400);
            return a;
        }
        if (id == SLIDE_IN_LEFT) return slide(-0.5f, 0, 0, 1);
        if (id == SLIDE_OUT_RIGHT) return slide(0, 0.5f, 1, 0);
        return read(c, load(c, id));
    }

    private static Animation slide(float x0, float x1, float a0, float a1) {
        AnimationSet s = new AnimationSet(true);
        int p = Animation.RELATIVE_TO_PARENT;
        s.addAnimation(new TranslateAnimation(p, x0, p, x1, p, 0, p, 0));
        s.addAnimation(new AlphaAnimation(a0, a1));
        s.setDuration(300);
        return s;
    }

    private static Animation read(Context c, Xml x) {
        switch (x.name) {
            case "set":
                AnimationSet s = new AnimationSet(c, x.attrs);
                for (Xml i : x.children) s.addAnimation(read(c, i));
                return s;
            case "alpha":
                return new AlphaAnimation(c, x.attrs);
            case "scale":
                return new ScaleAnimation(c, x.attrs);
            case "rotate":
                return new RotateAnimation(c, x.attrs);
            case "translate":
                return new TranslateAnimation(c, x.attrs);
        }
        throw new RuntimeException("Unknown animation name: " + x.name);
    }

    public static LayoutAnimationController loadLayoutAnimation(Context c, int id) throws Resources.NotFoundException {
        Xml x = load(c, id);
        return x.name.equals("gridLayoutAnimation") ? new GridLayoutAnimationController(c, x.attrs) : new LayoutAnimationController(c, x.attrs);
    }

    public static Animation makeInAnimation(Context c, boolean fromLeft) {
        return slide(fromLeft ? -0.5f : 0.5f, 0, 0, 1);
    }

    public static Animation makeOutAnimation(Context c, boolean toRight) {
        return slide(0, toRight ? 0.5f : -0.5f, 1, 0);
    }

    public static Animation makeInChildBottomAnimation(Context c) {
        AnimationSet s = new AnimationSet(true);
        int p = Animation.RELATIVE_TO_SELF;
        s.addAnimation(new TranslateAnimation(p, 0, p, 0, p, 1, p, 0));
        s.addAnimation(new AlphaAnimation(0, 1));
        s.setDuration(300);
        return s;
    }

    public static Interpolator loadInterpolator(Context c, int id) throws Resources.NotFoundException {
        // android.R.anim and android.R.interpolator
        switch (id) {
            case 0x10a0004:
            case 0x10c0006:
                return new AccelerateDecelerateInterpolator();
            case 0x10a0005:
            case 0x10c0000:
                return new AccelerateInterpolator();
            case 0x10c0002:
                return new AccelerateInterpolator(1.5f);
            case 0x10a0006:
            case 0x10c0001:
                return new DecelerateInterpolator();
            case 0x10c0003:
                return new DecelerateInterpolator(1.5f);
            case 0x10a0007:
            case 0x10c0007:
                return new AnticipateInterpolator();
            case 0x10a0008:
            case 0x10c0008:
                return new OvershootInterpolator();
            case 0x10a0009:
            case 0x10c0009:
                return new AnticipateOvershootInterpolator();
            case 0x10a000a:
            case 0x10c000a:
                return new BounceInterpolator();
            case 0x10a000b:
            case 0x10c000b:
                return new LinearInterpolator();
            case 0x10a000c:
            case 0x10c000c:
                return new CycleInterpolator(1);
            case 0x10c0004:
                return new AccelerateInterpolator(2.5f);
            case 0x10c0005:
                return new DecelerateInterpolator(2.5f);
            case 0x10c000d:
                return new PathInterpolator(0.4f, 0, 0.2f, 1);
            case 0x10c000e:
                return new PathInterpolator(0, 0, 0.2f, 1);
            case 0x10c000f:
                return new PathInterpolator(0.4f, 0, 1, 1);
        }
        Xml x = load(c, id);
        Attrs a = x.attrs;
        switch (x.name) {
            case "linearInterpolator":
                return new LinearInterpolator();
            case "accelerateInterpolator":
                return new AccelerateInterpolator(a.real("factor", 1));
            case "decelerateInterpolator":
                return new DecelerateInterpolator(a.real("factor", 1));
            case "accelerateDecelerateInterpolator":
                return new AccelerateDecelerateInterpolator();
            case "cycleInterpolator":
                return new CycleInterpolator(c, a);
            case "anticipateInterpolator":
                return new AnticipateInterpolator(c, a);
            case "overshootInterpolator":
                return new OvershootInterpolator(a.real("tension", 2));
            case "anticipateOvershootInterpolator":
                return new AnticipateOvershootInterpolator(c, a);
            case "bounceInterpolator":
                return new BounceInterpolator();
            case "pathInterpolator":
                return new PathInterpolator(c, a);
        }
        throw new RuntimeException("Unknown interpolator name: " + x.name);
    }
}
