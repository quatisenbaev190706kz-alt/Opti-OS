import java.util.*;

/**
 * Prints what the language and the core library do. tools/test-framework.sh
 * runs it on the desktop Java and on Opti-OS and compares the output.
 */
public class Core {
    interface Shape {
        double area();

        default String about() {
            return name() + " " + String.format("%.3f", area());
        }

        String name();
    }

    static class Circle implements Shape {
        final double r;

        Circle(double r) {
            this.r = r;
        }

        public double area() {
            return Math.PI * r * r;
        }

        public String name() {
            return "circle";
        }
    }

    static class Square extends Circle {
        Square(double a) {
            super(a);
        }

        public double area() {
            return r * r;
        }

        public String about() {
            return "a " + super.about();
        }

        public String name() {
            return "square";
        }
    }

    enum Op {
        ADD("+") {
            int apply(int a, int b) {
                return a + b;
            }
        },
        MUL("*") {
            int apply(int a, int b) {
                return a * b;
            }
        };

        final String sign;

        Op(String s) {
            sign = s;
        }

        abstract int apply(int a, int b);
    }

    static int initialised = 0;

    static class Lazy {
        static int value = ++initialised;
    }

    static class Res implements AutoCloseable {
        final String n;

        Res(String n) {
            this.n = n;
            p("open " + n);
        }

        public void close() {
            p("close " + n);
        }
    }

    static void p(Object o) {
        System.out.println(o);
    }

    static void ints() {
        int[] v = {0, 1, -1, 7, -7, 31, 1 << 30, Integer.MAX_VALUE, Integer.MIN_VALUE, 123456789};
        for (int a : v) {
            StringBuilder b = new StringBuilder();
            for (int c : v) {
                b.append(a + c).append(' ').append(a - c).append(' ').append(a * c).append(' ');
                if (c != 0) b.append(a / c).append(' ').append(a % c).append(' ');
                b.append(a << c).append(' ').append(a >> c).append(' ').append(a >>> c).append(' ').append(a & c).append(' ').append(a | c).append(' ').append(a ^ c).append(' ');
                b.append(a < c).append(a == c).append(Integer.compare(a, c)).append(';');
            }
            p(b);
            p((byte) a + " " + (short) a + " " + (int) (char) a + " " + (long) a + " " + (float) a + " " + (double) a + " " + -a + " " + ~a);
            p(Integer.toHexString(a) + " " + Integer.toBinaryString(a) + " " + Integer.toString(a, 7) + " " + Integer.bitCount(a) + " " + Integer.numberOfLeadingZeros(a) + " " + Integer.numberOfTrailingZeros(a) + " " + Integer.highestOneBit(a) + " " + Integer.signum(a) + " " + Integer.rotateLeft(a, 5));
            p((a + 5) + " " + (a * 100) + " " + (a + 40000) + " " + (3 - a) + " " + (a / 10) + " " + (a % 10) + " " + (a & 255) + " " + (a >> 3));
        }
        long[] w = {0, 1, -1, 1L << 40, -(1L << 40) - 3, Long.MAX_VALUE, Long.MIN_VALUE, 9876543210L};
        for (long a : w) {
            StringBuilder b = new StringBuilder();
            for (long c : w) {
                b.append(a + c).append(' ').append(a - c).append(' ').append(a * c).append(' ');
                if (c != 0) b.append(a / c).append(' ').append(a % c).append(' ');
                b.append(a << c).append(' ').append(a >> (int) c).append(' ').append(a >>> c).append(' ').append(a & c).append(a | c).append(a ^ c).append(a < c).append(Long.compare(a, c)).append(';');
            }
            p(b);
            p((int) a + " " + (float) a + " " + (double) a + " " + -a + " " + ~a + " " + Long.toHexString(a) + " " + Long.toString(a, 36) + " " + Long.valueOf(a).hashCode());
        }
    }

    static void floats() {
        double[] v = {0, -0.0, 1, -1.5, 0.1, 1e10, 1.0 / 3, 1e-5, 123456.789, 1e7, 9999999, 1e300, Double.NaN, Double.POSITIVE_INFINITY, Double.NEGATIVE_INFINITY, 2.5, 3.5, -2.5};
        for (double a : v) {
            StringBuilder b = new StringBuilder();
            for (double c : v) b.append(a + c).append(' ').append(a * c).append(' ').append(a / c).append(' ').append(a % c).append(' ').append(a < c).append(a >= c).append(a == c).append(Double.compare(a, c)).append(Math.max(a, c)).append(';');
            p(b);
            float f = (float) a;
            p((int) a + " " + (long) a + " " + f + " " + (int) f + " " + (long) f + " " + Math.floor(a) + " " + Math.ceil(a) + " " + Math.rint(a) + " " + Math.round(a) + " " + Math.round(f) + " " + Math.abs(a) + " " + -a);
            p(Double.toString(a) + " " + Float.toString(f * 3) + " " + Double.doubleToLongBits(a) + " " + Float.floatToIntBits(f) + " " + Double.valueOf(a).hashCode() + " " + Math.signum(a));
        }
        p(String.format("%.6f %.6f %.6f %.6f", Math.sin(1), Math.cos(2), Math.atan2(1, -2), Math.sqrt(2)));
        p(String.format("%.6f %.6f %.6f", Math.pow(2, 0.5), Math.exp(1), Math.log(10)));
        p(1.0f / 3 + " " + 16777217f + " " + 1e-10f + " " + 3.4e38f * 10);
        p(Math.floorMod(-7, 3) + " " + Math.floorDiv(-7, 3) + " " + Math.toDegrees(Math.PI) + " " + Math.hypot(3, 4));
    }

    static void strings() {
        String s = "Привет, World! 😀";
        p(s + s.length() + s.charAt(3) + (int) s.charAt(16) + s.indexOf("World") + s.indexOf('o', 10) + s.lastIndexOf("l") + s.hashCode());
        p(s.toUpperCase() + s.toLowerCase() + s.substring(3, 9) + s.replace('l', 'L') + s.replace("World", "мир") + s.contains("рив") + s.startsWith("При") + s.endsWith("😀"));
        p("  a b ".trim() + "|" + "abc".compareTo("abd") + "abc".compareTo("ab") + "ABC".equalsIgnoreCase("abc") + "aaa".replace("a", "bb") + "abc".replace("", "-"));
        p(Arrays.toString("a,b,,c,,".split(",")) + Arrays.toString("a,b,,c,,".split(",", -1)) + Arrays.toString("a,b,c".split(",", 2)) + Arrays.toString(" x  y z".split("\\s+")) + Arrays.toString("abc".split("")) + Arrays.toString("1.2.3".split("\\.")) + Arrays.toString("a1;b,c".split("[;,]")) + Arrays.toString("".split(",")));
        p(String.join("-", "x", "y", "z") + String.join("+", Arrays.asList("1", "2")) + String.valueOf((Object) null) + String.valueOf(new char[] {'o', 'k'}) + new String(new char[] {'a', 'b', 'c'}, 1, 2));
        StringBuilder b = new StringBuilder("hello");
        b.append(1).append('c').append(2.5).append(3L).append(true).append((String) null).append(1.5f).append(new char[] {'x'}).insert(0, "<<").insert(2, 7).reverse();
        p(b + " " + b.length() + b.indexOf("l") + b.charAt(2));
        b.setCharAt(0, '#');
        b.deleteCharAt(1).delete(2, 5).replace(0, 2, "@@@").setLength(8);
        p(b);
        p(String.format("%d|%5d|%-5d|%05d|%+d|%,d|%x|%X|%c|%b|%s|%10s|%-10s|%%|%.2f|%8.3f|%08.2f|%,.2f|%2$s", 42, 42, 42, 42, 42, 1234567, 255, 255, 'z', true, "str", "right", "left", 3.14159, 2.71828, -1.5, 9876543.215));
        String x = "key", y = new String("key");
        p((x == y) + " " + x.equals(y) + " " + (x == y.intern()) + " " + (x == "k" + "ey"));
        for (String k : new String[] {"one", "two", "Aa", "BB", "none"}) {
            switch (k) {
                case "one": p(1); break;
                case "two": p(2); break;
                case "Aa": p("Aa"); break;
                case "BB": p("BB"); break;
                default: p("?");
            }
        }
        for (String n : new String[] {"12", "-7", "+5", " 5", "", "abc", "99999999999", "7f"}) {
            try {
                p(Integer.parseInt(n));
            } catch (NumberFormatException e) {
                p("bad");
            }
            try {
                p(Long.parseLong(n, 16));
            } catch (NumberFormatException e) {
                p("bad");
            }
        }
        p(Double.parseDouble("1e3") + Double.parseDouble(" -2.5 ") + Float.parseFloat("1.1f"));
        p(Character.isLetter('ж') + "" + Character.isDigit('5') + Character.isUpperCase('Ж') + Character.toUpperCase('ж') + Character.getNumericValue('b') + Character.isWhitespace('\t') + (char) ('a' + 1) + ('a' + 1));
    }

    static int depth(int n) {
        return depth(n + 1) + 1;
    }

    static int tryFinally(int n) {
        try {
            if (n == 0) return 10;
            if (n == 1) throw new IllegalStateException("one");
            return 20;
        } catch (IllegalStateException e) {
            return 30;
        } finally {
            p("finally " + n);
        }
    }

    static void fails(Runnable r) {
        try {
            r.run();
            p("no exception");
        } catch (RuntimeException e) {
            p(e.getClass().getName());
        }
    }

    static void exceptions() {
        p(tryFinally(0) + tryFinally(1) + tryFinally(2));
        final int[] a = {1, 2, 3};
        final Object o = "s";
        fails(new Runnable() { public void run() { a[3] = 1; } });
        fails(new Runnable() { public void run() { a[-1]++; } });
        fails(new Runnable() { public void run() { p((Integer) o); } });
        fails(new Runnable() { public void run() { p(a[0] / (a[0] - 1)); } });
        fails(new Runnable() { public void run() { p(5L % (a[0] - 1)); } });
        fails(new Runnable() { public void run() { p(((String) null).length()); } });
        fails(new Runnable() { public void run() { p(new int[a[0] - 5]); } });
        fails(new Runnable() { public void run() { "abc".substring(5); } });
        fails(new Runnable() { public void run() { Object[] x = new String[1]; x[0] = 5; } });
        fails(new Runnable() { public void run() { new ArrayList<String>().get(0); } });
        fails(new Runnable() { public void run() { new ArrayList<String>().iterator().next(); } });
        fails(new Runnable() { public void run() { List<Integer> l = new ArrayList<>(Arrays.asList(1, 2, 3)); for (Integer i : l) l.remove(i); } });
        fails(new Runnable() { public void run() { throw null; } });
        fails(new Runnable() { public void run() { Op.valueOf("DIV"); } });
        try {
            depth(0);
        } catch (StackOverflowError e) {
            p("deep");
        }
        try (Res x = new Res("a"); Res y = new Res("b")) {
            p("body");
            throw new RuntimeException("in body", new Exception("cause"));
        } catch (RuntimeException e) {
            p(e + " / " + e.getCause() + " / " + e.getMessage());
        }
        int n = 0;
        outer:
        for (int i = 0; i < 5; i++) {
            for (int j = 0; j < 5; j++) {
                if (j == 3) continue outer;
                if (i == 3) break outer;
                n += i * j;
            }
        }
        p(n);
    }

    static void collections() {
        List<Integer> l = new ArrayList<>();
        for (int i = 0; i < 20; i++) l.add(i * 7 % 11);
        p(l + " " + l.indexOf(5) + l.lastIndexOf(5) + l.contains(99) + l.subList(3, 7) + l.hashCode());
        l.remove(3);
        l.remove((Integer) 5);
        l.add(2, 100);
        l.addAll(4, Arrays.asList(1, 2, 3));
        l.set(0, -1);
        Collections.sort(l);
        p(l);
        Collections.sort(l, Collections.reverseOrder());
        p(l + " " + Collections.max(l) + Collections.min(l) + Collections.frequency(l, 1));
        l.removeAll(Arrays.asList(1, 2, 3));
        for (Iterator<Integer> i = l.iterator(); i.hasNext(); ) if (i.next() % 2 == 0) i.remove();
        p(l + " " + l.size() + Arrays.toString(l.toArray(new Integer[0])));
        Collections.reverse(l);
        l.subList(1, 3).clear();
        p(l + " " + l.equals(new ArrayList<>(l)) + l.isEmpty());

        Map<String, Integer> t = new TreeMap<>();
        Map<String, Integer> h = new LinkedHashMap<>();
        for (String w : "the quick brown fox jumps over the lazy dog the end".split(" ")) {
            t.put(w, t.containsKey(w) ? t.get(w) + 1 : 1);
            Integer c = h.get(w);
            h.put(w, c == null ? 1 : c + 1);
        }
        p(t + " " + h + " " + t.equals(h) + " " + (t.hashCode() == h.hashCode()));
        h.remove("fox");
        h.keySet().remove("dog");
        h.values().remove(3);
        p(h.keySet() + " " + h.values() + h.size() + h.get("nothing"));
        TreeMap<Integer, String> n = new TreeMap<>();
        for (int i = 0; i < 100; i += 10) n.put(i, "v" + i);
        p(n.floorKey(35) + " " + n.ceilingKey(35) + " " + n.higherKey(30) + " " + n.lowerKey(30) + " " + n.firstKey() + " " + n.lastEntry() + " " + n.floorKey(-1));
        Map<Integer, Integer> big = new HashMap<>();
        for (int i = 0; i < 5000; i++) big.put(i * 31, i);
        long sum = 0;
        for (int i = 0; i < 5000; i += 3) sum += big.remove(i * 31);
        for (Map.Entry<Integer, Integer> e : big.entrySet()) sum = sum * 31 + (e.getValue() - e.getKey() / 31) + 1;
        p(big.size() + " " + sum);

        Set<String> s = new TreeSet<>(Arrays.asList("b", "a", "c", "a"));
        p(s + " " + s.add("a") + s.add("d") + s.contains("d") + new HashSet<>(s).equals(s));
        Deque<Integer> d = new ArrayDeque<>();
        for (int i = 0; i < 30; i++) if (i % 3 == 0) d.addFirst(i); else d.addLast(i);
        p(d + " " + d.pollFirst() + d.pollLast() + d.peekFirst() + d.size());
        LinkedList<Integer> k = new LinkedList<>(d);
        k.add(5, -5);
        k.remove(2);
        k.removeFirst();
        k.push(77);
        p(k + " " + k.getLast() + k.indexOf(-5));
        PriorityQueue<Integer> q = new PriorityQueue<>();
        for (int i = 0; i < 50; i++) q.add(i * 37 % 101);
        StringBuilder b = new StringBuilder();
        while (!q.isEmpty()) b.append(q.poll()).append(' ');
        p(b);
        Stack<String> st = new Stack<>();
        st.push("x");
        st.push("y");
        p(st.pop() + st.peek() + st.size());

        int[] a = new int[1000];
        Random r = new Random(42);
        for (int i = 0; i < a.length; i++) a[i] = r.nextInt(500) - 250;
        int[] c = a.clone();
        Arrays.sort(a);
        p(Arrays.toString(Arrays.copyOfRange(a, 0, 20)) + a[999] + " " + Arrays.hashCode(a) + " " + Arrays.hashCode(c) + Arrays.binarySearch(a, a[500]) / 1000);
        p(r.nextLong() + " " + r.nextDouble() + " " + r.nextFloat() + " " + r.nextBoolean() + " " + r.nextGaussian() + " " + r.nextInt());
        List<Integer> sh = new ArrayList<>(Arrays.asList(1, 2, 3, 4, 5, 6, 7, 8));
        Collections.shuffle(sh, new Random(7));
        p(sh);
        double[] dd = {3, Double.NaN, -0.0, 0.0, -1, 2};
        Arrays.sort(dd);
        p(Arrays.toString(dd));
        String[] w = {"pear", "Apple", "fig", "apple", "Banana"};
        Arrays.sort(w, String.CASE_INSENSITIVE_ORDER);
        p(Arrays.asList(w));
        int[][] m = new int[3][4];
        m[1][2] = 5;
        long[] la = {1, 2};
        char[] ca = {'a', 'b'};
        byte[] ba = {-1, (byte) 200};
        short[] sa = {(short) 40000};
        boolean[] za = {true, false};
        Object[] oa = {1, "x", null, la};
        p(Arrays.deepToString(m) + Arrays.toString(la) + Arrays.toString(ca) + Arrays.toString(ba) + Arrays.toString(sa) + Arrays.toString(za) + Arrays.deepToString(oa) + m.length + m[0].length);
    }

    static void objects() {
        Shape[] v = {new Circle(2), new Square(3)};
        for (Shape s : v) p(s.about() + " " + (s instanceof Square) + s.getClass().getName() + s.getClass().getSimpleName());
        for (Op o : Op.values()) {
            switch (o) {
                case ADD: p("add"); break;
                case MUL: p("mul"); break;
            }
            p(o + o.sign + o.apply(6, 7) + o.ordinal() + o.compareTo(Op.MUL) + Op.valueOf(o.name()));
        }
        EnumMap<Op, String> e = new EnumMap<>(Op.class);
        e.put(Op.MUL, "m");
        e.put(Op.ADD, "a");
        p(e);
        p(initialised);
        p(Lazy.value + Lazy.value);
        p(initialised);
        Integer a = 127, b = 127, c = 1000, d = 1000;
        p((a == b) + "" + c.equals(d) + (c + d) + new Object().equals(null) + Objects.hash(1, "a", null));
        Comparator<String> byLength = new Comparator<String>() {
            public int compare(String x, String y) {
                return x.length() - y.length();
            }
        };
        List<String> l = new ArrayList<>(Arrays.asList("ccc", "a", "bb", "aa", "c"));
        Collections.sort(l, byLength);
        p(l);
        final int base = 10;
        java.util.function.Function<Integer, Integer> f = x -> x + base;
        Runnable r = () -> p("lambda " + f.apply(5));
        r.run();
        java.util.function.Supplier<List<String>> make = ArrayList::new;
        List<String> made = make.get();
        made.add("z");
        l.forEach(made::add);
        made.removeIf(x -> x.startsWith("c"));
        made.replaceAll(String::toUpperCase);
        made.sort(Comparator.comparing(String::length).thenComparing(Comparator.naturalOrder()));
        p(made);
        Map<String, Integer> counts = new TreeMap<>();
        for (String s : "a b a c a".split(" ")) counts.merge(s, 1, Integer::sum);
        counts.computeIfAbsent("z", k -> 26);
        p(counts + " " + counts.getOrDefault("q", -1));
        try {
            Object o = Class.forName("Core$Lazy");
            p(o);
            Class.forName("no.Such");
        } catch (ClassNotFoundException x) {
            p(x.getMessage());
        }
        char x = 'a';
        x += 1;
        x++;
        byte y = 127;
        y++;
        int z = 5;
        z = z++ + ++z;
        long s = 1;
        s <<= 35;
        s |= 1;
        p(x + " " + y + " " + z + " " + s + " " + (z > 5 ? 1 : 2.0));
    }

    /** Enough garbage to run the collector many times while live data is checked. */
    static void memory() {
        List<int[]> keep = new ArrayList<>();
        Map<String, String> map = new HashMap<>();
        for (int i = 0; i < 60000; i++) {
            int[] t = new int[100];
            t[0] = i;
            if (i % 600 == 0) keep.add(t);
            String k = "k" + i % 500;
            map.put(k, k + i);
        }
        long sum = 0;
        for (int[] t : keep) sum += t[0] + t.length;
        for (int i = 0; i < 500; i++) sum += map.get("k" + i).hashCode();
        p(keep.size() + " " + map.size() + " " + sum);
    }

    static void sieve() {
        boolean[] c = new boolean[200000];
        int n = 0;
        for (int i = 2; i < c.length; i++) {
            if (c[i]) continue;
            n++;
            for (int j = i * 2; j < c.length; j += i) c[j] = true;
        }
        p(n);
    }

    public static void test() {
        ints();
        floats();
        strings();
        exceptions();
        collections();
        objects();
        memory();
        sieve();
    }

    public static void main(String[] a) {
        test();
    }
}
