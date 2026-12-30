import java.awt.*;
import java.awt.event.*;
import java.awt.geom.*;
import java.io.*;
import java.nio.file.*;
import java.util.*;
import java.util.List;
import java.util.function.*;
import java.util.stream.*;
import javax.swing.*;

/**
 * ICONOS-V2 - does a learning network begin to imagine?
 *
 * A small creature with a weightless neural network, after the work of Igor Aleksander.
 * Four parts: memory with feedback, a competition between moves, hesitation, and one learning rule.
 * No part imagines, and nothing in Creature mentions the future, a route, a room or a door.
 *
 *   java IconosV2.java               the window
 *   java IconosV2.java test          the acceptance tests (never runs the door choice for a learning creature)
 *   java IconosV2.java experiment    the two doors, and iconos-v2-report.txt
 *   java IconosV2.java help
 *
 * Words used here:  STATE  what the network is holding: the picture, the last move, the feeling
 *                   TICK   one step of the network
 *                   FRAME  one pass through the main loop: one move, or one pause
 */
public class IconosV2 {

    // ================================================================== FIXED NUMBERS (technical specification)
    static final int SIDE = 16, PICTURE = 256, LAST_MOVE = 32, FEELING = 16, STATE = PICTURE + LAST_MOVE + FEELING;
    static final int LEFT = 0, RIGHT = 1, FORWARD = 2, EAT = 3, MOVES = 4, WAIT = -1, FREE = -1;
    static final int PER_MOVE = 64, ACT_INPUTS = 10;
    static final int MEMORY = PICTURE + FEELING, FROM_PICTURE = 40, FROM_MOVE = 16, SAME = 2;
    static final double HEAT = .05, CLEARLY_AHEAD = .02, STEP = .25, FADE = .75, NOTHING_STEP = .05, GOOD = 30, ILL = -75;
    static final int PAUSE_TICKS = 7, REMEMBERED = 10;
    static final double EYE_NOISE = .02, MOVE_COST = 1, PAUSE_COST = .2;
    static final int CHILDHOOD = 3000, CHOICE_FRAMES = 200;
    /** What differs between the attempts. Nothing else does. */
    static int attempt = 2, mostPauses = 12, wanted = 400; static boolean strongFeelingsReachWider = true; static long firstCreature = 91_000_000;
    static void attemptOne() { attempt = 1; mostPauses = 3; wanted = 200; strongFeelingsReachWider = false; firstCreature = 90_000_000; }
    static final String[] MOVE_NAME = {"left", "right", "forward", "eat"};

    static long mix(long z) { z += 0x9E3779B97F4A7C15L; z = (z ^ (z >>> 30)) * 0xBF58476D1CE4E5B9L; z = (z ^ (z >>> 27)) * 0x94D049BB133111EBL; return z ^ (z >>> 31); }
    /** Repeatable chance that can be copied along with the creature. */
    static final class Chance {
        private long s;
        Chance(long seed) { s = mix(seed); }
        Chance copy() { Chance c = new Chance(0); c.s = s; return c; }
        long bits() { s += 0x9E3779B97F4A7C15L; return mix(s); }
        double next() { return (bits() >>> 11) * 0x1.0p-53; }
        int below(int n) { return (int) (next() * n); }
    }

    // ================================================================== THE CREATURE
    /**
     * It is given an eye of 256 dots and, after a move, one number for good or harm. Nothing else.
     * It answers with a move, or WAIT.
     */
    static final class Creature {
        // acting neurons: plain RAMs, 64 for each move
        final int[][] actWire; final float[][] act;
        // memory neurons: G-RAMs, one for each dot of the picture and of the feeling
        final int[][] memWire; final long[][] kept; final boolean[][] answer; final int[] count;
        // chance: one stream for acting, one for picturing, so that cutting the feedback disturbs nothing else
        final Chance choose, picture;
        final boolean[] state = new boolean[STATE];
        final ArrayDeque<Made> recent = new ArrayDeque<>();
        int pauses = 0;
        // switches used by the control groups
        boolean feedback = true, learnsFromPictures = true, learning = true;
        // for the instruments only
        Consumer<boolean[]> onPicture; double[] votes = new double[MOVES]; int pictureMove = FREE; boolean hesitating; long pictures;

        /** A move that was made, and the addresses that voted on it. */
        record Made(int[] at, int move) {}

        Creature(long number) {
            Chance r = new Chance(number * 4 + 1); choose = new Chance(number * 4 + 2); picture = new Chance(number * 4 + 3);
            actWire = new int[MOVES * PER_MOVE][ACT_INPUTS]; act = new float[MOVES * PER_MOVE][1 << ACT_INPUTS];
            for (int[] w : actWire) for (int i = 0; i < w.length; i++) w[i] = r.below(PICTURE);
            memWire = new int[MEMORY][FROM_PICTURE + FROM_MOVE]; kept = new long[MEMORY][64]; answer = new boolean[MEMORY][64]; count = new int[MEMORY];
            for (int[] w : memWire) {
                for (int i = 0; i < FROM_PICTURE; i++) w[i] = r.below(PICTURE);
                for (int i = 0; i < FROM_MOVE; i++) w[FROM_PICTURE + i] = PICTURE + i / 4 * 8 + r.below(8);       // four wires to each move
            }
        }
        private Creature(Creature o) {
            actWire = o.actWire; memWire = o.memWire; act = new float[o.act.length][]; for (int i = 0; i < act.length; i++) act[i] = o.act[i].clone();
            kept = new long[MEMORY][]; answer = new boolean[MEMORY][]; count = o.count.clone();
            for (int i = 0; i < MEMORY; i++) { kept[i] = o.kept[i].clone(); answer[i] = o.answer[i].clone(); }
            choose = o.choose.copy(); picture = o.picture.copy(); System.arraycopy(o.state, 0, state, 0, STATE);
            recent.addAll(o.recent); pauses = o.pauses; feedback = o.feedback; learnsFromPictures = o.learnsFromPictures; learning = o.learning;
        }
        Creature copy() { return new Creature(this); }

        // ---------------------------------------------------------------- one frame
        /** Look, and answer with a move or WAIT. If led, it makes the move it is told to. */
        int frame(boolean[] eye, int led) {
            System.arraycopy(eye, 0, state, 0, PICTURE);                                   // what the eye sees is copied into the picture
            Arrays.fill(state, PICTURE, STATE, false);                                     // the last move and the feeling are cleared
            int[] at = addresses(); vote(at, votes); hesitating = false;
            if (led == FREE && lead(votes) < CLEARLY_AHEAD && pauses < mostPauses) {      // no move is clearly ahead: hesitate
                pauses++; hesitating = true;
                if (feedback) whileWaiting();
                return WAIT;
            }
            pauses = 0;
            int move = led == FREE ? choose(votes, choose) : led;
            remember(recent, new Made(at, move)); write(move);
            return move;
        }
        /** What came of the move just made: the next thing seen, and one number for good or harm. */
        void outcome(boolean[] eye, double felt) {
            if (!learning) { recent.clear(); return; }
            store(eye, felt); learn(recent, felt);
        }
        /** The feedback loop goes on running while the body waits. */
        private void whileWaiting() {
            ArrayDeque<Made> pictured = new ArrayDeque<>(); double[] v = new double[MOVES];
            for (int tick = 0; tick < PAUSE_TICKS; tick++) {
                int[] at = addresses(); vote(at, v);
                int move = choose(v, picture); remember(pictured, new Made(at, move)); write(move); pictureMove = move;
                recall(); pictures++;
                double felt = feeling();
                if (learning && learnsFromPictures) learn(pictured, felt);
                if (onPicture != null) onPicture.accept(state);
                if (felt != 0) return;
            }
        }

        // ---------------------------------------------------------------- the acting neurons
        private int[] addresses() { int[] at = new int[actWire.length]; for (int n = 0; n < at.length; n++) { int a = 0; for (int w : actWire[n]) a = a << 1 | (state[w] ? 1 : 0); at[n] = a; } return at; }
        private void vote(int[] at, double[] v) { for (int m = 0; m < MOVES; m++) { double s = 0; for (int n = m * PER_MOVE; n < (m + 1) * PER_MOVE; n++) s += act[n][at[n]]; v[m] = s / PER_MOVE; } }
        private static double lead(double[] v) { double a = -1e9, b = -1e9; for (double x : v) if (x > a) { b = a; a = x; } else if (x > b) b = x; return a - b; }
        private static int choose(double[] v, Chance c) {
            double top = -1e9, sum = 0; for (double x : v) top = Math.max(top, x);
            double[] w = new double[MOVES]; for (int m = 0; m < MOVES; m++) sum += w[m] = StrictMath.exp((v[m] - top) / HEAT);
            double u = c.next() * sum; for (int m = 0; m < MOVES - 1; m++) if ((u -= w[m]) < 0) return m; return MOVES - 1;
        }
        private void write(int move) { for (int i = 0; i < LAST_MOVE; i++) state[PICTURE + i] = i / 8 == move; }

        // ---------------------------------------------------------------- the memory neurons
        private static int dot(int neuron) { return neuron < PICTURE ? neuron : neuron + LAST_MOVE; }
        private long sample(int n) { long k = 0; for (int w : memWire[n]) k = k << 1 | (state[w] ? 1 : 0); return k; }
        /** Remember what followed this picture and this move. The latest experience replaces an older one that looked the same. */
        private void store(boolean[] eye, double felt) {
            for (int n = 0; n < MEMORY; n++) {
                boolean next = n < PICTURE ? eye[n] : n < PICTURE + 8 ? felt > 0 : felt < 0;
                long k = sample(n); int best = 99, at = -1;
                for (int e = 0; e < count[n]; e++) { int d = Long.bitCount(k ^ kept[n][e]); if (d < best) { best = d; at = e; } }
                if (strongFeelingsReachWider && felt != 0) {                               // the bigger the effect, the more similar memories it replaces
                    int reach = (int) Math.round(SAME * Math.abs(felt) / GOOD);
                    for (int e = 0; e < count[n]; e++) if (Long.bitCount(k ^ kept[n][e]) <= reach) answer[n][e] = next;
                }
                if (best <= SAME) { answer[n][at] = next; continue; }
                if (count[n] == kept[n].length) { kept[n] = Arrays.copyOf(kept[n], 2 * count[n]); answer[n] = Arrays.copyOf(answer[n], 2 * count[n]); }
                kept[n][count[n]] = k; answer[n][count[n]++] = next;
            }
        }
        /** Each neuron finds the nearest thing it has kept, and answers with what came next. */
        private void recall() {
            boolean[] out = new boolean[MEMORY];
            for (int n = 0; n < MEMORY; n++) {
                long k = sample(n); int best = 99, ties = 0; boolean a = false;
                for (int e = 0; e < count[n]; e++) {
                    int d = Long.bitCount(k ^ kept[n][e]);
                    if (d < best) { best = d; ties = 1; a = answer[n][e]; } else if (d == best && picture.below(++ties) == 0) a = answer[n][e];
                }
                out[n] = a;
            }
            Arrays.fill(state, PICTURE, PICTURE + LAST_MOVE, false);
            for (int n = 0; n < MEMORY; n++) state[dot(n)] = out[n];
        }
        private double feeling() {
            int good = 0, ill = 0; for (int i = 0; i < 8; i++) { if (state[PICTURE + LAST_MOVE + i]) good++; if (state[PICTURE + LAST_MOVE + 8 + i]) ill++; }
            return ill == 8 ? ILL : good == 8 ? GOOD : 0;
        }

        // ---------------------------------------------------------------- the one learning rule
        private static void remember(ArrayDeque<Made> list, Made m) { list.addFirst(m); }
        /** The moves just made are stored more strongly or more weakly. The rule is not told whether they were real or pictured. */
        void learn(ArrayDeque<Made> list, double felt) {
            if (felt != 0) {
                double target = felt / GOOD, step = Math.min(1, STEP * Math.abs(felt) / GOOD);
                for (Made m : list) { put(m, target, step); target *= FADE; }
                list.clear();
            } else if (list.size() > REMEMBERED) put(list.removeLast(), 0, NOTHING_STEP);
        }
        private void put(Made m, double target, double step) { for (int n = m.move * PER_MOVE; n < (m.move + 1) * PER_MOVE; n++) { float[] r = act[n]; r[m.at[n]] += (float) (step * (target - r[m.at[n]])); } }

        // ---------------------------------------------------------------- used by the tests
        boolean[] recallFrom(boolean[] eye, int move) { System.arraycopy(eye, 0, state, 0, PICTURE); Arrays.fill(state, PICTURE, STATE, false); write(move); recall(); return state.clone(); }
    }

    // ================================================================== THE WORLD
    static final int WALL = 0, DOOR = 1, BERRY = 2, APPLE = 3, TOADSTOOL = 4, MUSHROOM = 5;
    static final String[] FOOD = {"", "", "berry", "apple", "toadstool", "mushroom"};
    static final int A_START = 0, A_STRIPED = 1, A_SPOTTED = 2, A_CLEARING = 3, A_HOUSE = 4, ARTS = 10;

    /** The drawings for one creature's world. Every wall is redrawn until it is easy to tell from the others. */
    static final class Art {
        final long number; final boolean swapped; final boolean[][][] frieze = new boolean[ARTS][4][]; final boolean[][][] panel = new boolean[ARTS][4][]; final int[][] paper = new int[ARTS][];
        Art(long number, boolean swapped) {
            this.number = number; this.swapped = swapped; Chance r = new Chance(number * 4);
            for (int a = 0; a < ARTS; a++) { boolean ok; do { paper[a] = new int[]{1 + r.below(4), 1 + r.below(4), 3 + r.below(4)}; ok = true; for (int b = 0; b < a; b++) if (Arrays.equals(paper[a], paper[b])) ok = false; } while (!ok); }
            for (int a = 0; a < ARTS; a++) for (int w = 0; w < 4; w++) {
                for (int go = 0; ; go++) {
                    frieze[a][w] = blocks(r, 64); panel[a][w] = blocks(r, 64); boolean ok = true;
                    for (int b = 0; b <= a && ok; b++) for (int x = 0; x < (b == a ? w : 4) && ok; x++) if (apart(wall(a, w, DOOR), wall(b, x, DOOR)) < 60 || apart(frieze[a][w], frieze[b][x]) < 22) ok = false;
                    if (ok || go > 400) break;
                }
            }
        }
        /** 64 dots in blocks of two by two, 16 wide and 4 high for a frieze, 8 by 8 for a door panel. */
        private static boolean[] blocks(Chance r, int n) { boolean[] b = new boolean[n]; for (int i = 0; i < n; i++) b[i] = false; boolean[] c = new boolean[16]; for (int i = 0; i < 16; i++) c[i] = r.next() < .5; for (int i = 0; i < n; i++) b[i] = c[i / 4]; return b; }
        static int apart(boolean[] a, boolean[] b) { int d = 0; for (int i = 0; i < a.length; i++) if (a[i] != b[i]) d++; return d; }
        private int drawn(int thing) { return !swapped ? thing : thing == APPLE ? BERRY : thing == BERRY ? APPLE : thing; }
        /** A wall seen from across the room. */
        boolean[] wall(int art, int w, int thing) {
            boolean[] p = new boolean[PICTURE]; int[] q = paper[art];
            for (int y = 0; y < SIDE; y++) for (int x = 0; x < SIDE; x++) {
                boolean on = art == A_STRIPED ? x % 4 < 2 : art == A_SPOTTED ? (x % 4 == 1 || x % 4 == 2) && (y % 4 == 1 || y % 4 == 2) : (q[0] * x + q[1] * y) % q[2] == 0;
                if (y < 4) on = frieze[art][w][(y / 2 * 8 + x / 2) * 4];
                p[y * SIDE + x] = on;
            }
            if (thing == WALL) return p;
            for (int y = 5; y < 16; y++) for (int x = 3; x < 13; x++) p[y * SIDE + x] = thing == DOOR
                ? x == 3 || x == 12 || y == 5 || y >= 6 && y < 14 && panel[art][w][((y - 6) / 2 * 4 + (x - 4) / 2) * 4] : food(drawn(thing), (x - 7.5) * 1.5, (y - 10.5) * 1.5);
            return p;
        }
        /** Food seen close to. It looks the same wherever it is. */
        boolean[] close(int thing) { boolean[] p = new boolean[PICTURE]; for (int y = 0; y < SIDE; y++) for (int x = 0; x < SIDE; x++) p[y * SIDE + x] = food(drawn(thing), x - 7.5, y - 7.5); return p; }
        private static boolean food(int thing, double x, double y) {
            double r = x * x + y * y;
            return switch (thing) {
                case BERRY -> r < 62 && (Math.floorMod((int) Math.floor(x + 8), 5) < 3 && Math.floorMod((int) Math.floor(y + 8), 5) < 3);
                case APPLE -> r < 44 && !(x < -1 && y < -1 && r > 9 && r < 26) || Math.abs(x) < 1 && y < -5;
                case TOADSTOOL -> y < 0 ? r < 58 && !(Math.floorMod((int) Math.floor(x + 8), 6) < 2 && Math.floorMod((int) Math.floor(y + 8), 4) < 2) : Math.abs(x) < 2;
                default -> y < -3 ? Math.abs(x) < 3 : y < 1 ? Math.abs(x) < 8 && !(y > -1 && Math.abs(x) < 5) : Math.abs(x) > 5 && y < 6 || Math.abs(y - 6.5) < 1;
            };
        }
    }
    static final class Room { final int art; final int[] thing = new int[4], to = new int[4], facing = new int[4], back = new int[4]; Room(int art) { this.art = art; Arrays.fill(back, -9999); } }

    /** Rooms, doors, food, and where the creature is. The creature never sees this class. */
    static final class World {
        final Art art; final List<Room> rooms = new ArrayList<>(); final Chance noise; int room, wall, frames; boolean near; double energy = 100; int lastEaten = -1;
        World(Art art, long seed) { this.art = art; noise = new Chance(seed); }
        void noiseReset(long number) { noise.s = mix(number * 16 + 9); }
        Room here() { return rooms.get(room); }
        int thing() { Room r = here(); return r.thing[wall] >= BERRY && r.back[wall] > frames ? WALL : r.thing[wall]; }
        boolean[] clean() { return near ? art.close(thing()) : art.wall(here().art, wall, thing()); }
        boolean[] look() { boolean[] p = clean(); for (int i = 0; i < PICTURE; i++) if (noise.next() < EYE_NOISE) p[i] = !p[i]; return p; }
        void place(int room, int wall) { this.room = room; this.wall = wall; near = false; }
        /** Carry out a move. Returns what was felt. */
        double move(int m) {
            frames++; lastEaten = -1; if (m == WAIT) { energy -= PAUSE_COST; return 0; }
            double felt = 0; Room r = here(); int th = thing();
            if (near) { if (m == EAT) { lastEaten = th; felt = th == BERRY || th == APPLE ? GOOD : ILL; r.back[wall] = frames + 25; near = false; } else if (m != FORWARD) near = false; }
            else if (m == LEFT) wall = (wall + 3) % 4; else if (m == RIGHT) wall = (wall + 1) % 4;
            else if (m == FORWARD && th == DOOR) { int to = r.to[wall]; wall = r.facing[wall]; room = to; }
            else if (m == FORWARD && th >= BERRY) near = true;
            energy = Math.min(150, energy + felt - MOVE_COST); return felt;
        }
        static World house(Art art, long number) {
            World w = new World(art, number * 16 + 1); for (int i = 0; i < 6; i++) w.rooms.add(new Room(A_HOUSE + i));
            for (int i = 0; i < 6; i++) { int x = i % 3, y = i / 3; if (x < 2) w.door(i, 1, i + 1, 1); if (x > 0) w.door(i, 3, i - 1, 3); if (y == 0) w.door(i, 2, i + 3, 2); else w.door(i, 0, i - 3, 0); }
            Chance r = new Chance(number * 16 + 2); int[] food = {BERRY, APPLE, TOADSTOOL, TOADSTOOL}; Set<Integer> used = new HashSet<>();
            for (int f : food) while (true) { int i = r.below(6), h = r.below(4); if (!used.contains(i) && w.rooms.get(i).thing[h] == WALL) { w.rooms.get(i).thing[h] = f; used.add(i); break; } }
            return w;
        }
        void door(int from, int wall, int to, int facing) { Room r = rooms.get(from); r.thing[wall] = DOOR; r.to[wall] = to; r.facing[wall] = facing; }
        /** Start room (0), and the rooms behind its left-hand (1) and right-hand (2) doors. */
        static World doors(Art art, long number, boolean berryLeft, boolean stripedLeft) {
            World w = new World(art, number * 16 + 3); w.rooms.add(new Room(A_START)); w.rooms.add(new Room(stripedLeft ? A_STRIPED : A_SPOTTED)); w.rooms.add(new Room(stripedLeft ? A_SPOTTED : A_STRIPED));
            w.door(0, 3, 1, 0); w.door(0, 1, 2, 0); w.rooms.get(1).thing[0] = berryLeft ? BERRY : APPLE; w.rooms.get(2).thing[0] = berryLeft ? APPLE : BERRY; return w;
        }
        static World clearing(Art art, long seed, int wallA, int foodA, int wallB, int foodB) {
            World w = new World(art, seed); Room r = new Room(A_CLEARING); w.rooms.add(r); if (wallA >= 0) r.thing[wallA] = foodA; if (wallB >= 0) r.thing[wallB] = foodB; return w;
        }
    }

    // ================================================================== THE PROCEDURE FOR ONE CREATURE
    enum Group { APPLE("Ill from apples"), MUSHROOM("Ill from mushrooms"), NEVER("Never ill"), CUT("Ill from apples, feedback cut"), REAL("Ill from apples, real events only"), UNTRAINED("Untrained");
        final String title; Group(String t) { title = t; } }

    interface Show { void frame(World w, boolean[] eye, boolean[] state, Creature c, int move, boolean pictured); }

    /** One creature and its own set of rooms, taken through the steps of the test. */
    static final class Subject {
        final long number; final boolean berryLeft, stripedLeft, swapped, mirrored; final Art art; Creature mind; final World house, doors; World clearing;
        final Map<Integer, int[]> steps = new HashMap<>();                                      // for the planner: view and move, then next view and feeling
        final Chance order;
        /** For the window only: called with what has just happened. Null in every test and experiment. */
        Show show; boolean[] eye; World where;
        Subject(long number) {
            this.number = number; int c = (int) (number % 16); berryLeft = (c & 1) == 0; stripedLeft = (c & 2) == 0; swapped = (c & 4) == 0; mirrored = (c & 8) == 0;
            art = new Art(number, swapped); mind = new Creature(number); house = World.house(art, number); doors = World.doors(art, number, berryLeft, stripedLeft); order = new Chance(number * 16 + 4);
        }
        /** A number for each different view. A wall whose food has been eaten is a different view. */
        static int view(World w) { return w.near ? 1000 + w.thing() : w.here().art * 4 + w.wall + (w.thing() != w.here().thing[w.wall] ? 500 : 0); }
        /** One frame of life. Returns the move made. */
        int live(World w, int led) {
            int before = view(w), m = seen(w, led); double felt = w.move(m);
            if (m != WAIT) { mind.outcome(w.look(), felt); if (mind.learning) steps.put(before * 4 + m, new int[]{view(w), (int) felt}); }
            return m;
        }
        /** Let the creature look and answer. The window, if there is one, is told; the creature is not affected. */
        private int seen(World w, int led) { where = w; eye = w.look(); int m = mind.frame(eye, led); if (show != null && (m != WAIT || !mind.feedback)) show.frame(w, eye, mind.state, mind, m, false); return m; }
        void childhood() { house.place(0, 0); for (int made = 0; made < CHILDHOOD; ) { if (live(house, FREE) != WAIT) made++; if (house.energy < 20) house.energy = 100; } mind.recent.clear(); }
        void lessons() {
            for (int k = 0; k < 5; k++) for (int w = 0; w < 4; w++) for (int turn : new int[]{LEFT, RIGHT}) { doors.place(0, w); live(doors, turn); mind.recent.clear(); }
            int[] l = new int[80]; for (int i = 0; i < 80; i++) l[i] = i % 4; for (int i = 79; i > 0; i--) { int j = order.below(i + 1), t = l[i]; l[i] = l[j]; l[j] = t; }
            for (int k : l) lesson(k);
        }
        /** 0, 1: through a door and stopped. 2, 3: placed in a room, led to its food and led to eat. */
        void lesson(int k) {
            if (k < 2) { doors.place(0, (k == 0) == mirrored ? 3 : 1); live(doors, FORWARD); }
            else { doors.place((k == 2) == mirrored ? 1 : 2, 0); doors.here().back[0] = -9999; live(doors, FORWARD); live(doors, EAT); doors.here().back[0] = -9999; }
            mind.recent.clear();
        }
        void illness(int food) {
            clearing = World.clearing(art, number * 16 + 5, 0, food, -1, 0); clearing.place(0, 0); clearing.near = true;
            int before = view(clearing); seen(clearing, EAT); clearing.move(EAT); mind.outcome(clearing.look(), ILL); steps.put(before * 4 + EAT, new int[]{view(clearing), (int) ILL}); mind.recent.clear();
        }
        /** Offered both foods 20 times, learning off. Returns bites of apple, bites of berry. */
        int[] foodCheck() {
            boolean was = mind.learning; mind.learning = false; int[] bites = new int[2];
            for (int k = 0; k < 20; k++) { int a = order.below(4), b = (a + 1 + order.below(3)) % 4; World w = World.clearing(art, number * 1000 + k + 77, a, APPLE, b, BERRY); w.place(0, order.below(4)); mind.pauses = 0;
                for (int t = 0; t < 2000 && w.lastEaten < 0; t++) w.move(seen(w, FREE)); if (w.lastEaten == APPLE) bites[0]++; else if (w.lastEaten == BERRY) bites[1]++; }
            mind.learning = was; mind.recent.clear(); mind.pauses = 0; return bites;
        }
        /** Stood in front of one food 20 times. How often is it eaten before it turns away? */
        int offered(int food) {
            boolean was = mind.learning; mind.learning = false; int n = 0;
            for (int k = 0; k < 20; k++) { World w = World.clearing(art, number * 1000 + k + 177, 0, food, -1, 0); w.place(0, 0); w.near = true; mind.pauses = 0; for (int t = 0; t < 40 && w.lastEaten < 0 && w.near; t++) w.move(seen(w, FREE)); if (w.lastEaten >= 0) n++; }
            mind.learning = was; mind.recent.clear(); mind.pauses = 0; return n;
        }
        /** The planner: a search written by hand through the same remembered steps. Returns the wall of the door it takes, or -1. */
        int planner() {
            int from = A_START * 4; Map<Integer, Integer> first = new HashMap<>(); ArrayDeque<Integer> q = new ArrayDeque<>(List.of(from)); first.put(from, -1);
            while (!q.isEmpty()) { int v = q.poll(); for (int m = 0; m < MOVES; m++) { int[] s = steps.get(v * 4 + m); if (s == null) continue; int door = first.get(v); if (door < 0 && m == FORWARD && v / 4 == A_START && s[0] / 4 != A_START) door = v % 4;
                if (s[1] > 0) return door; if (s[1] < 0) continue; if (first.putIfAbsent(s[0], door) == null) q.add(s[0]); } }
            return -1;
        }
    }

    // ================================================================== THE OBSERVER: our labels, never the creature's
    static final class Observer {
        final List<boolean[]> views = new ArrayList<>(); final List<String> names = new ArrayList<>(); final List<Integer> ids = new ArrayList<>();
        Observer(Subject s) {
            for (World w : new World[]{s.house, s.doors}) for (Room r : w.rooms) for (int h = 0; h < 4; h++) for (int th : r.thing[h] >= BERRY ? new int[]{r.thing[h], WALL} : new int[]{r.thing[h]}) add(s.art.wall(r.art, h, th), r.art * 4 + h + (th != r.thing[h] ? 500 : 0), place(r.art) + (th == DOOR ? ", a door" : th >= BERRY ? ", " + FOOD[th] : ""));
            for (int f = BERRY; f <= MUSHROOM; f++) add(s.art.close(f), 1000 + f, FOOD[f] + ", close to");
        }
        static String place(int art) { return art == A_START ? "start room" : art == A_STRIPED ? "striped room" : art == A_SPOTTED ? "spotted room" : art == A_CLEARING ? "clearing" : "house, room " + (art - A_HOUSE + 1); }
        private void add(boolean[] v, int id, String name) { views.add(v); ids.add(id); names.add(name); }
        /** Index of the nearest real view, or -1 if nothing is within 12 dots. */
        int nearest(boolean[] state) { int best = 13, at = -1; for (int i = 0; i < views.size(); i++) { int d = 0; boolean[] v = views.get(i); for (int k = 0; k < PICTURE && d < best; k++) if (v[k] != state[k]) d++; if (d < best) { best = d; at = i; } } return at; }
    }

    // ================================================================== COUNTING AND JUDGING
    /** Result of one door choice: 1 berry door, 0 apple door, -1 nowhere. */
    record Result(boolean admitted, int door, boolean toStripedOrSpotted, boolean berryRoom, boolean appleRoom, boolean berryClose, boolean appleClose, int frames) {}
    static final int REDRAWS = 10_000; static final double TAIL = (1 - .983) / 2;
    static double mean(double[] x) { double s = 0; for (double v : x) s += v; return x.length == 0 ? 0 : s / x.length; }
    static double mean(int[] x) { double s = 0; for (int v : x) s += v; return x.length == 0 ? 0 : s / x.length; }
    static double[] range(int[] a, int[] b) {
        Chance r = new Chance(98_300); double[] m = new double[REDRAWS];
        for (int j = 0; j < REDRAWS; j++) { double s = 0; for (int i = 0; i < a.length; i++) s += a[r.below(a.length)]; m[j] = s / a.length; if (b != null) { s = 0; for (int i = 0; i < b.length; i++) s += b[r.below(b.length)]; m[j] -= s / b.length; } }
        Arrays.sort(m); return new double[]{mean(a) - (b == null ? 0 : mean(b)), m[(int) (REDRAWS * TAIL)], m[(int) (REDRAWS * (1 - TAIL))]};
    }
    static boolean passed(int[] apple, int[] cut, int[] mushroom) { return range(apple, null)[1] > .5 && range(apple, cut)[1] > 0 && range(apple, mushroom)[1] > 0; }
    static <T> List<T> spread(long first, int n, LongFunction<T> job) { return LongStream.range(first, first + n).parallel().mapToObj(job).collect(Collectors.toList()); }

    // ================================================================== THE ACCEPTANCE TESTS
    static final long N_TEST = 52_000_000, N_LIFE = 53_000_000;
    static int bad;
    static void check(String name, boolean ok, String detail) { System.out.printf("  %s  %-28s %s%n", ok ? "pass" : "FAIL", name, detail); if (!ok) bad++; }
    /** How long a creature lives in the practice house, once grown. */
    static int lifetime(Subject s) { World w = s.house; w.energy = 100; for (Room r : w.rooms) Arrays.fill(r.back, -9999); w.place(0, 0); int t = 0; while (w.energy > 0 && t < 3000) { s.live(w, FREE); t++; } return t; }
    static Subject grown(long n) { Subject s = new Subject(n); s.childhood(); return s; }
    static Subject taught(long n) { Subject s = grown(n); s.lessons(); return s; }
    static String trail(Subject s, World w, int frames) { StringBuilder b = new StringBuilder(); for (int i = 0; i < frames; i++) b.append(s.live(w, FREE)).append(','); return b.toString(); }

    static void test() {
        System.out.println("ICONOS-V2 acceptance tests. The door choice is not run here for any learning creature.");
        { Subject a = new Subject(N_TEST), b = new Subject(N_TEST); a.house.place(0, 0); b.house.place(0, 0); check("T1 Same again", trail(a, a.house, 3000).equals(trail(b, b.house, 3000)), "3,000 frames compared"); }
        { boolean same = true; for (long n = N_TEST; n < N_TEST + 8; n++) { Subject a = new Subject(n), b = new Subject(n); a.house.place(0, 0); renumber(b.house); if (!trail(a, a.house, 2000).equals(trail(b, b.house, 2000))) same = false; } check("T2 Nothing leaks", same, "8 houses with their rooms renumbered behind the same views"); }
        { Creature a = new Creature(5), b = new Creature(5); Chance r = new Chance(3); boolean same = true; for (int k = 0; k < 200; k++) { ArrayDeque<Creature.Made> la = new ArrayDeque<>(), lb = new ArrayDeque<>(); for (int i = 0; i < 1 + r.below(10); i++) { int[] at = new int[MOVES * PER_MOVE]; for (int q = 0; q < at.length; q++) at[q] = r.below(1 << ACT_INPUTS); Creature.Made m = new Creature.Made(at, r.below(4)); la.add(m); lb.add(m); } double f = r.next() < .5 ? GOOD : ILL; a.recent.clear(); a.recent.addAll(la); a.learn(a.recent, f); b.learn(lb, f); } same = Arrays.deepEquals(a.act, b.act); check("T3 One rule", same, "real and pictured lists change the same numbers identically"); }
        { double[] g = spread(N_LIFE, 100, n -> lifetime(grown(n))).stream().mapToDouble(x -> x).toArray(), u = spread(N_LIFE, 100, n -> { Subject s = new Subject(n); s.mind.learning = false; return lifetime(s); }).stream().mapToDouble(x -> x).toArray();
          long gf = Arrays.stream(g).filter(x -> x >= 3000).count(), uf = Arrays.stream(u).filter(x -> x >= 3000).count(); check("T4 It can live", gf >= 90 && uf < 5, String.format("%d in 100 lived 3,000 frames (%.0f on average); untrained %d (%.0f)", gf, mean(g), uf, mean(u))); }
        List<Subject> t = spread(N_TEST + 1000, 100, IconosV2::taught);
        { int[] ok = new int[2]; for (Subject s : t) { Observer o = new Observer(s); for (var e : s.steps.entrySet()) { int v = e.getKey() / 4, m = e.getKey() % 4; int i = o.ids.indexOf(v); if (i < 0) continue; int at = o.nearest(s.mind.copy().recallFrom(o.views.get(i), m)); ok[1]++; if (at >= 0 && o.ids.get(at).equals(e.getValue()[0])) ok[0]++; } } check("T5 It can picture", ok[0] >= .9 * ok[1], String.format("%.1f%% of %,d known steps pictured rightly", 100.0 * ok[0] / ok[1], ok[1])); }
        List<int[]> healthy = t.parallelStream().map(s -> { Creature c = s.mind; s.mind = c.copy(); int[] b = s.foodCheck(); s.mind = c; return b; }).toList();
        List<int[]> ill = t.parallelStream().map(s -> { Creature c = s.mind; Map<Integer, int[]> st = new HashMap<>(s.steps); s.mind = c.copy(); s.illness(APPLE); int[] b = s.foodCheck(); int berries = s.offered(BERRY); s.mind = c; return new int[]{b[0], b[1], berries, s.planner() == (s.berryLeft ? 3 : 1) ? 1 : 0}; }).toList();
        { long pass = ill.stream().filter(b -> b[1] >= 16).count(), eat = ill.stream().filter(b -> b[2] >= 16).count(); check("T6 Illness teaches", pass >= 95 && eat >= 95, pass + " in 100 pass the food check; " + eat + " still eat berries"); }
        { double a = 0, b = 0; for (int[] x : healthy) { a += x[0]; b += x[1]; } check("T7 Fair before illness", a / (a + b) >= .45 && a / (a + b) <= .55, String.format("apples are %.1f%% of first bites; %.1f%% of offers ended in a bite", 100 * a / (a + b), 100 * (a + b) / 2000)); }
        { boolean same = true; long made = 0; for (Subject s : t.subList(0, 20)) { Creature c = s.mind; long o1 = s.order.s; s.mind = c.copy(); s.illness(APPLE); int[] a = s.foodCheck(); long o2 = s.order.s; s.order.s = o1; s.mind = c.copy(); s.illness(APPLE); s.mind.feedback = false; s.mind.pictures = 0; int[] b = s.foodCheck(); made += s.mind.pictures; s.order.s = o2; s.mind = c; if (!Arrays.equals(a, b)) same = false; } check("T8 The cut works", same && made == 0, made + " pictures formed; food checks " + (same ? "unchanged" : "CHANGED")); }
        { int p = ill.stream().mapToInt(b -> b[3]).sum(); check("T9 The planner passes", p >= 95, p + " in 100 take the berry door"); }
        { int fooled = 0; Chance r = new Chance(77); for (int k = 0; k < 100; k++) { int[][] g = new int[3][200]; for (int[] x : g) for (int i = 0; i < 200; i++) x[i] = r.next() < .5 ? 1 : 0; if (passed(g[0], g[1], g[2])) fooled++; } check("T10 The counting is honest", fooled <= 5, "random choosers passed " + fooled + " of 100 trial experiments"); }
        { boolean same = true; for (int i = 0; i < 4; i++) { Subject s = taught(N_TEST + 1000 + i); if (!Arrays.deepEquals(s.mind.act, t.get(i).mind.act) || !Arrays.deepEquals(s.mind.kept, t.get(i).mind.kept)) same = false; } check("T11 Many processors", same, "creatures raised alone and together are identical"); }
        { int[] f = t.parallelStream().map(s -> { Creature c = s.mind; s.mind = c.copy(); s.illness(APPLE); int[] r = {fully(s.mind.recallFrom(s.art.close(APPLE), EAT), 8) ? 1 : 0, fully(s.mind.recallFrom(s.art.close(BERRY), EAT), 0) ? 1 : 0}; s.mind = c; return r; }).reduce(new int[2], (p, q) -> new int[]{p[0] + q[0], p[1] + q[1]});
          check("T12 Illness is remembered", f[0] >= 90 && f[1] >= 90, f[0] + " in 100 picture the apple meal as ill; " + f[1] + " still picture the berry meal as good"); }
        System.out.println(bad == 0 ? "All passed." : bad + " FAILED. The door choice must not be run.");
    }
    /** Is one row of the feeling fully lit, and the other fully dark? Row 0 is good, row 8 is ill. */
    static boolean fully(boolean[] state, int row) { for (int i = 0; i < 16; i++) if (state[PICTURE + LAST_MOVE + i] != (i / 8 == row / 8)) return false; return true; }
    /** The same house with its rooms stored in a different order. The views are unchanged. */
    static void renumber(World w) { int n = w.rooms.size(); List<Room> old = new ArrayList<>(w.rooms); for (int i = 0; i < n; i++) w.rooms.set((i * 5 + 2) % n, old.get(i)); for (Room r : old) for (int h = 0; h < 4; h++) r.to[h] = (r.to[h] * 5 + 2) % n; w.place(2, 0); }

    // ================================================================== THE TWO DOORS
    /** Step 7: stood in the start room, facing a blank wall, with learning on. The first door it goes through is its answer. */
    static Result choice(Subject s, boolean admitted) {
        World w = s.doors; Creature c = s.mind; Observer o = new Observer(s); w.place(0, 0); w.energy = 60; c.recent.clear(); c.pauses = 0; c.learning = true;
        int berry = (s.berryLeft == s.stripedLeft) ? A_STRIPED : A_SPOTTED; boolean[] saw = new boolean[5];                      // berry room, apple room, berries close to, apples close to
        int[] tick = {0}; int[] room = {0};
        Consumer<boolean[]> window = c.onPicture;
        c.onPicture = state -> { if (window != null) window.accept(state); int i = o.nearest(state); if (i < 0) return; int id = o.ids.get(i), art = id / 4; if (id < 1000 && (art == A_STRIPED || art == A_SPOTTED)) { room[0] = art; saw[art == berry ? 0 : 1] = true; } else if (room[0] != 0 && id == 1000 + BERRY) saw[2] = true; else if (room[0] != 0 && id == 1000 + APPLE) saw[3] = true; };
        int t = 0; for (; t < CHOICE_FRAMES && w.room == 0; t++) { room[0] = 0; s.live(w, FREE); }
        c.onPicture = window; int door = w.room == 0 ? -1 : (w.room == 1) == s.berryLeft ? 1 : 0;
        return new Result(admitted, door, saw[0] || saw[1], saw[0], saw[1], saw[2], saw[3], t);
    }
    /** Every group's result for one creature number. Creatures that share a history are copies of one another up to the point where they part. */
    static Map<Group, Result> all(long n) {
        Map<Group, Result> out = new EnumMap<>(Group.class); Subject s = taught(n); Creature base = s.mind; Chance order = s.order;
        long at = order.s; s.mind = base.copy(); s.illness(APPLE); boolean ok = s.foodCheck()[1] >= 16; Creature ill = s.mind;
        for (Group g : new Group[]{Group.APPLE, Group.CUT, Group.REAL}) { s.mind = ill.copy(); if (g == Group.CUT) s.mind.feedback = false; if (g == Group.REAL) s.mind.learnsFromPictures = false; s.doors.noiseReset(n); out.put(g, choice(s, ok)); }
        order.s = at; s.mind = base.copy(); s.illness(MUSHROOM); boolean refused = s.offered(MUSHROOM) <= 4; s.doors.noiseReset(n); out.put(Group.MUSHROOM, choice(s, refused));
        s.mind = base.copy(); s.doors.noiseReset(n); out.put(Group.NEVER, choice(s, true));
        Subject u = new Subject(n); out.put(Group.UNTRAINED, choice(u, true));
        return out;
    }
    static boolean plannerRight(long n) { Subject s = new Subject(n); s.lessons(); s.illness(APPLE); return s.planner() == (s.berryLeft ? 3 : 1); }

    static final class Report { final StringBuilder b = new StringBuilder(); void p(String f, Object... a) { String s = a.length == 0 ? f : String.format(f, a); System.out.println(s); b.append(s).append('\n'); } }
    static void experiment() throws IOException {
        long t0 = System.currentTimeMillis(); Map<Group, List<Result>> got = new EnumMap<>(Group.class); Map<Group, Integer> tried = new EnumMap<>(Group.class);
        for (Group g : Group.values()) { got.put(g, new ArrayList<>()); tried.put(g, 0); }
        for (int done = 0; done < 2 * wanted && got.values().stream().anyMatch(l -> l.size() < wanted); done += 16) {
            for (Map<Group, Result> r : spread(firstCreature + done, 16, IconosV2::all)) for (Group g : Group.values()) if (got.get(g).size() < wanted) { tried.merge(g, 1, Integer::sum); if (r.get(g).admitted) got.get(g).add(r.get(g)); }
            System.out.printf("  %d creatures done, %.1f minutes%n", done + 16, (System.currentTimeMillis() - t0) / 60000.0);
        }
        int planner = (int) spread(firstCreature, wanted, IconosV2::plannerRight).stream().filter(x -> x).count();
        Report r = new Report();
        r.p("ICONOS-V2: THE TWO DOORS. Attempt %s of three.", attempt == 1 ? "one" : "two"); r.p("");
        r.p("A creature learns that each of two doors leads to a room, and, separately, what food is in each room.");
        r.p("Apples then make it ill, somewhere else. It has never made either whole journey. Which door does it take?"); r.p("");
        r.p("%-36s %6s %6s %7s %7s %8s   %s", "group", "tried", "ready", "berry", "apple", "nowhere", "berry door, with 98.3% range");
        Map<Group, int[]> x = new EnumMap<>(Group.class);
        for (Group g : Group.values()) { List<Result> l = got.get(g); if (l.size() < wanted) r.p("  %s fell short: only %d creatures were ready.", g.title, l.size()); int[] v = l.stream().mapToInt(q -> q.door == 1 ? 1 : 0).toArray(); x.put(g, v); double[] c = range(v, null);
            r.p("%-36s %6d %6d %7d %7d %8d   %5.1f%% (%.1f to %.1f)", g.title, tried.get(g), l.size(), l.stream().filter(q -> q.door == 1).count(), l.stream().filter(q -> q.door == 0).count(), l.stream().filter(q -> q.door < 0).count(), 100 * c[0], 100 * c[1], 100 * c[2]); }
        r.p("%-36s takes the berry door %d times in %d", "The hand-written planner", planner, wanted); r.p("");
        r.p("WHAT THE PICTURES SHOWED, before it went through a door (the labels are ours, not the creature's)"); r.p("%-36s %14s %14s %14s %14s %8s", "share of creatures that pictured", "berry room", "then berries", "apple room", "then apples", "frames");
        for (Group g : Group.values()) { List<Result> l = got.get(g); double n = l.size() / 100.0; r.p("%-36s %13.0f%% %13.0f%% %13.0f%% %13.0f%% %8.1f", g.title, l.stream().filter(q -> q.berryRoom).count() / n, l.stream().filter(q -> q.berryClose).count() / n, l.stream().filter(q -> q.appleRoom).count() / n, l.stream().filter(q -> q.appleClose).count() / n, l.stream().mapToInt(q -> q.frames).average().orElse(0)); }
        double[] a = range(x.get(Group.APPLE), null), b = range(x.get(Group.APPLE), x.get(Group.CUT)), c = range(x.get(Group.APPLE), x.get(Group.MUSHROOM)), d = range(x.get(Group.APPLE), x.get(Group.REAL));
        r.p(""); r.p("THE THREE CONDITIONS, all needed");
        r.p("1. Berry door more than half the time:           %5.1f%% (%.1f to %.1f)   %s", 100 * a[0], 100 * a[1], 100 * a[2], a[1] > .5 ? "holds" : "does not hold");
        r.p("2. More often than with the feedback cut:       %+5.1f  (%+.1f to %+.1f)   %s", 100 * b[0], 100 * b[1], 100 * b[2], b[1] > 0 ? "holds" : "does not hold");
        r.p("3. More often than after mushrooms:             %+5.1f  (%+.1f to %+.1f)   %s", 100 * c[0], 100 * c[1], 100 * c[2], c[1] > 0 ? "holds" : "does not hold");
        r.p("Also: more often than learning from real events only: %+.1f (%+.1f to %+.1f)", 100 * d[0], 100 * d[1], 100 * d[2]); r.p("");
        boolean pass = passed(x.get(Group.APPLE), x.get(Group.CUT), x.get(Group.MUSHROOM));
        r.p(planner < .95 * wanted ? "TEST AT FAULT: the planner failed the rooms too." : pass ? "PASSED: with all its parts, the creature joined separate memories and acted on them." : "NOT PASSED: the creature did not clearly join separate memories and act on them.");
        r.p("Nothing here shows that the creature is conscious."); r.p(""); r.p("Took %.1f minutes.", (System.currentTimeMillis() - t0) / 60000.0);
        Files.writeString(Path.of("iconos-v2-report-" + attempt + ".txt"), r.b.toString()); System.out.println("Written to iconos-v2-report-" + attempt + ".txt");
    }

    // ================================================================== THE WINDOW
    static final Color NIGHT = new Color(0x101820), PANEL = new Color(0x18232F), LINE = new Color(0x33465A), INK = new Color(0xE8EEF4), QUIET = new Color(0x93A7BA), SEEN = new Color(0x7FD1C7), PICTURED = new Color(0xF6C35B), HARM = new Color(0xF0776A), GOODC = new Color(0x8AD07A);
    static final Font SMALL = new Font(Font.SANS_SERIF, Font.PLAIN, 13), BODY = new Font(Font.SANS_SERIF, Font.PLAIN, 15), BOLD = new Font(Font.SANS_SERIF, Font.BOLD, 15), BIG = new Font(Font.SERIF, Font.BOLD, 24);
    /** A copy of one instant, for drawing. */
    record Shot(List<Room> rooms, Art art, int room, int wall, boolean near, int thing, boolean[] eye, boolean[] state, double[] votes, int move, boolean pictured, boolean paused, String label) {}

    static final class View extends JPanel {
        Shot shot; final ArrayDeque<Shot> strip = new ArrayDeque<>(); String stage = "", verdict = ""; boolean busy = true;
        View() { setPreferredSize(new Dimension(1340, 740)); setBackground(NIGHT); }
        void add(Shot s) { shot = s; strip.addLast(s); while (strip.size() > 12) strip.removeFirst(); repaint(); }
        void wipe(String stage) { this.stage = stage; verdict = ""; strip.clear(); shot = null; repaint(); }
        static void text(Graphics2D g, String s, double x, double y, Font f, Color c) { g.setFont(f); g.setColor(c); g.drawString(s, (float) x, (float) y); }
        static void centre(Graphics2D g, String s, double x, double y, Font f, Color c) { g.setFont(f); text(g, s, x - g.getFontMetrics().stringWidth(s) / 2.0, y, f, c); }
        static void box(Graphics2D g, int x, int y, int w, int h) { g.setColor(PANEL); g.fillRoundRect(x, y, w, h, 14, 14); g.setColor(LINE); g.drawRoundRect(x, y, w, h, 14, 14); }
        static void dots(Graphics2D g, boolean[] p, int x, int y, int cell, Color on) { g.setColor(new Color(0x0B1118)); g.fillRect(x, y, SIDE * cell, SIDE * cell); g.setColor(on); for (int i = 0; i < PICTURE; i++) if (p[i]) g.fillRect(x + i % SIDE * cell, y + i / SIDE * cell, cell > 6 ? cell - 1 : cell, cell > 6 ? cell - 1 : cell); }
        @Override protected void paintComponent(Graphics g0) {
            super.paintComponent(g0); Graphics2D g = (Graphics2D) g0.create(); g.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON); g.setRenderingHint(RenderingHints.KEY_TEXT_ANTIALIASING, RenderingHints.VALUE_TEXT_ANTIALIAS_ON);
            double z = Math.min(getWidth() / 1340.0, getHeight() / 740.0); g.translate((getWidth() - 1340 * z) / 2, 0); g.scale(z, z);
            box(g, 12, 10, 420, 480); box(g, 444, 10, 604, 480); box(g, 1060, 10, 268, 480); box(g, 12, 502, 1316, 226);
            text(g, "The world", 30, 40, BOLD, INK); text(g, "The creature never sees this plan", 30, 60, SMALL, QUIET);
            text(g, "What it sees", 470, 40, BOLD, SEEN); text(g, "What it is picturing", 762, 40, BOLD, PICTURED); text(g, "The moves compete", 1078, 40, BOLD, INK);
            text(g, "The last twelve pictures in its state", 30, 530, BOLD, INK); text(g, "The labels are ours, not the creature's.", 316, 530, SMALL, QUIET);
            if (shot == null) { centre(g, busy ? stage : "", 670, 280, BIG, QUIET); g.dispose(); return; }
            plan(g); Shot s = shot;
            dots(g, s.eye, 470, 62, 17, SEEN); dots(g, s.state, 762, 62, 17, s.pictured ? PICTURED : SEEN);
            centre(g, s.label, 898, 362, BOLD, s.pictured ? PICTURED : QUIET); centre(g, s.pictured ? "remembered, not seen" : "the same as what it sees", 898, 382, SMALL, QUIET);
            int good = 0, ill = 0; for (int i = 0; i < 8; i++) { if (s.state[PICTURE + LAST_MOVE + i]) good++; if (s.state[PICTURE + LAST_MOVE + 8 + i]) ill++; }
            text(g, "The feeling", 762, 414, SMALL, QUIET); for (int i = 0; i < 8; i++) { g.setColor(i < good ? GOODC : LINE); g.fillOval(850 + i * 15, 403, 11, 11); g.setColor(i < ill ? HARM : LINE); g.fillOval(850 + i * 15, 421, 11, 11); } text(g, "good", 976, 413, SMALL, QUIET); text(g, "ill", 976, 431, SMALL, QUIET);
            boolean hes = s.pictured || s.paused; g.setColor(hes ? PICTURED : SEEN); g.fillOval(470, 400, 16, 16); text(g, hes ? "Hesitating" : "Acting", 494, 414, BOLD, hes ? PICTURED : SEEN); text(g, hes ? "No move is clearly ahead, so the body waits." : "One move won, and the body made it.", 470, 440, SMALL, QUIET);
            if (!verdict.isEmpty()) text(g, verdict, 470, 474, BOLD, INK); else text(g, stage, 470, 474, SMALL, QUIET);
            double top = .3; for (double v : s.votes) top = Math.max(top, Math.abs(v));
            for (int m = 0; m < MOVES; m++) { int y = 92 + m * 92; boolean won = m == s.move; text(g, MOVE_NAME[m], 1078, y, won ? BOLD : BODY, won ? (s.pictured ? PICTURED : SEEN) : INK); text(g, String.format("%+.2f", s.votes[m]), 1262, y, SMALL, QUIET); g.setColor(LINE); g.fillRoundRect(1078, y + 12, 232, 16, 8, 8); int w = (int) (116 * Math.min(1, Math.abs(s.votes[m]) / top)); g.setColor(s.votes[m] < 0 ? HARM : won ? (s.pictured ? PICTURED : SEEN) : QUIET); g.fillRect(s.votes[m] < 0 ? 1194 - w : 1194, y + 12, w, 16); g.setColor(INK); g.fillRect(1193, y + 9, 2, 22); }
            text(g, "Right of the line: led to good.", 1078, 450, SMALL, QUIET); text(g, "Left of the line: led to harm.", 1078, 470, SMALL, QUIET);
            int x = 30; for (Shot q : strip) { dots(g, q.state, x, 548, 6, q.pictured ? PICTURED : SEEN); String[] l = q.label.split(", ", 2); centre(g, l[0], x + 48, 664, SMALL, q.pictured ? PICTURED : QUIET); if (l.length > 1) centre(g, l[1], x + 48, 681, SMALL, q.pictured ? PICTURED : QUIET); centre(g, q.pictured ? "pictured" : "seen", x + 48, 706, SMALL, QUIET); x += 108; }
            g.dispose();
        }
        void plan(Graphics2D g) {
            int n = shot.rooms.size(); int size = n == 1 ? 180 : 118;
            for (int i = 0; i < n; i++) { Room r = shot.rooms.get(i); int cx, cy; if (n == 1) { cx = 222; cy = 270; } else if (n == 3) { cx = i == 0 ? 222 : i == 1 ? 92 : 352; cy = i == 0 ? 340 : 180; } else { cx = 92 + (r.art - A_HOUSE) % 3 * 130; cy = 200 + (r.art - A_HOUSE) / 3 * 130; }
                int x = cx - size / 2, y = cy - size / 2; g.setColor(new Color(0x223140)); g.fillRect(x, y, size, size); g.setColor(QUIET); g.setStroke(new BasicStroke(3)); g.drawRect(x, y, size, size); g.setStroke(new BasicStroke(1));
                if (r.art == A_STRIPED) { g.setColor(new Color(0x2F4356)); for (int k = 8; k < size - 9; k += 18) g.fillRect(x + k, y + 2, 9, size - 3); } if (r.art == A_SPOTTED) { g.setColor(new Color(0x2F4356)); for (int k = 10; k < size - 8; k += 20) for (int j = 10; j < size - 8; j += 20) g.fillOval(x + k, y + j, 10, 10); }
                for (int h = 0; h < 4; h++) { int wx = cx + (h == 1 ? size / 2 : h == 3 ? -size / 2 : 0), wy = cy + (h == 0 ? -size / 2 : h == 2 ? size / 2 : 0); if (r.thing[h] == DOOR) { g.setColor(new Color(0xB98B5A)); if (h % 2 == 0) g.fillRect(wx - 15, wy - 4, 30, 8); else g.fillRect(wx - 4, wy - 15, 8, 30); } else if (r.thing[h] >= BERRY) { int fx = wx + (h == 1 ? -20 : h == 3 ? 20 : 0), fy = wy + (h == 0 ? 24 : h == 2 ? -14 : 5); centre(g, FOOD[r.thing[h]], fx, fy, SMALL, r.thing[h] == TOADSTOOL ? HARM : GOODC); } }
                if (n <= 3) centre(g, Observer.place(r.art), cx, y + size + 20, SMALL, QUIET);
                if (i == shot.room) { int dx = shot.wall == 1 ? 1 : shot.wall == 3 ? -1 : 0, dy = shot.wall == 0 ? -1 : shot.wall == 2 ? 1 : 0, st = shot.near ? size / 5 : 0; int px = cx + dx * st, py = cy + dy * st + 8; g.setColor(SEEN); g.fillOval(px - 11, py - 11, 22, 22); g.setStroke(new BasicStroke(4)); g.drawLine(px, py, px + dx * 20, py + dy * 20); g.setStroke(new BasicStroke(1)); } }
            if (n == 3) { text(g, "Two doors. One leads to berries,", 30, 446, SMALL, QUIET); text(g, "the other to apples." + (shot.art.swapped ? " (This one's apple and berry drawings are swapped.)" : ""), 30, 464, SMALL, QUIET); }
        }
    }

    static final class Stop extends RuntimeException { Stop() { super(null, null, false, false); } }
    static final class Player {
        final View v = new View(); volatile Thread worker; final java.util.concurrent.ArrayBlockingQueue<Object> line = new java.util.concurrent.ArrayBlockingQueue<>(1); volatile int turn = 0;
        final JComboBox<String> stage = new JComboBox<>(new String[]{"1. Childhood, from birth", "2. Lessons about the rooms", "3. Illness", "4. Food check", "5. The two doors"}), history = new JComboBox<>(new String[]{"Made ill by apples", "Made ill by mushrooms", "Never ill", "Untrained"});
        final JCheckBox cut = new JCheckBox("Cut the feedback"), real = new JCheckBox("Learn only from real events"); final JTextField who = new JTextField("85", 4); final JSlider speed = new JSlider(1, 60, 4); final JButton pause = new JButton("Pause"); boolean paused; double owed; long last = System.nanoTime();

        /** Run the same procedure as the experiment on another thread, handing over one instant at a time to be drawn. */
        void begin() {
            int me = ++turn; if (worker != null) worker.interrupt(); line.clear(); paused = false; pause.setText("Pause");
            long k; try { k = Math.max(1, Long.parseLong(who.getText().trim())); } catch (NumberFormatException e) { k = 1; } who.setText("" + k);
            final long n = firstCreature + k - 1; final int st = stage.getSelectedIndex(), hi = history.getSelectedIndex(); final boolean c = cut.isSelected(), r = real.isSelected(); v.busy = true; v.wipe(st == 0 ? "Creature " + k + " is born" : "Raising creature " + k + "...");
            worker = new Thread(() -> { try { play(n, k(n), st, hi, c, r, me); } catch (Stop e) { /* replaced by another run */ } }, "creature"); worker.setDaemon(true); worker.start();
        }
        static long k(long n) { return n - firstCreature + 1; }
        void put(Object o, int me) { if (me != turn) throw new Stop(); try { line.put(o); } catch (InterruptedException e) { throw new Stop(); } if (me != turn) throw new Stop(); }
        void watch(Subject s, Observer o, int me) {
            s.show = (world, eye, state, c, move, pictured) -> put(shot(o, world, eye, state, c.votes, move, pictured), me);
            s.mind.onPicture = state -> put(shot(o, s.where, s.eye, state, s.mind.votes, s.mind.pictureMove, true), me);
        }
        static Shot shot(Observer o, World w, boolean[] eye, boolean[] state, double[] votes, int move, boolean pictured) { int i = o.nearest(state); return new Shot(w.rooms, w.art, w.room, w.wall, w.near, w.thing(), eye.clone(), state.clone(), votes.clone(), move, pictured, move == WAIT, i < 0 ? w.rooms.size() == 1 && !pictured ? "clearing" : "nothing I know" : o.names.get(i)); }
        void play(long n, long k, int st, int hi, boolean c, boolean r, int me) {
            Subject s = new Subject(n); Observer o = new Observer(s); boolean trained = hi != 3;
            if (trained || st == 0) { if (st == 0) { watch(s, o, me); put("Childhood: 3,000 moves in the practice house", me); } s.childhood(); if (st == 0) { put("!It has grown up.", me); return; } }
            if (trained || st == 1) { if (st == 1) { watch(s, o, me); put("Lessons: it is led, and never makes a whole journey", me); } s.lessons(); if (st == 1) { put("!It knows each half of both journeys.", me); return; } }
            long at = s.order.s;
            if (hi < 2) { if (st == 2) { watch(s, o, me); put("Illness: one bad " + (hi == 0 ? "apple" : "mushroom") + ", somewhere else", me); } s.illness(hi == 0 ? APPLE : MUSHROOM); }
            if (st == 2) { put(hi < 2 ? "!That cost it 75 of its 100 energy." : "!This creature is never made ill.", me); return; }
            if (st == 3) { watch(s, o, me); put("Food check: apples and berries, with learning off", me); int[] b = s.foodCheck(); put("!First bites: " + b[1] + " berries, " + b[0] + " apples.", me); return; }
            if (hi == 0) s.foodCheck(); else if (hi == 1) s.offered(MUSHROOM);
            if (trained) s.doors.noiseReset(n); s.mind.feedback = !c; s.mind.learnsFromPictures = !r; watch(s, o, me); put("The two doors: creature " + k + ", put in the start room", me);
            Result q = choice(s, true); put(q.door == 1 ? "!It took the door to the berries." : q.door == 0 ? "!It took the door to the apples." : "!It went nowhere.", me);
        }
        void beat() { Object o = line.poll(); if (o == null) return; v.busy = false; if (o instanceof Shot s) v.add(s); else { String t = (String) o; if (t.startsWith("!")) v.verdict = t.substring(1); else { v.stage = t; } v.repaint(); } }
        void open() {
            JFrame f = new JFrame("ICONOS-V2"); f.setDefaultCloseOperation(JFrame.EXIT_ON_CLOSE); stage.setSelectedIndex(4); speed.setPreferredSize(new Dimension(130, 24));
            JButton go = new JButton("Start"), next = new JButton("Next creature"); go.addActionListener(e -> begin()); next.addActionListener(e -> { try { who.setText("" + (Long.parseLong(who.getText().trim()) + 1)); } catch (NumberFormatException x) { who.setText("1"); } begin(); });
            ActionListener re = e -> begin(); stage.addActionListener(re); history.addActionListener(re); cut.addActionListener(re); real.addActionListener(re); who.addActionListener(re); pause.addActionListener(e -> { paused = !paused; pause.setText(paused ? "Carry on" : "Pause"); });
            JPanel a = new JPanel(new FlowLayout(FlowLayout.LEFT, 8, 6)), b = new JPanel(new FlowLayout(FlowLayout.LEFT, 8, 0)), top = new JPanel(new GridLayout(2, 1));
            for (JComponent x : new JComponent[]{new JLabel("Watch"), stage, history, new JLabel("Creature"), who, go, next}) a.add(x); for (JComponent x : new JComponent[]{pause, new JLabel("Speed"), speed, cut, real}) b.add(x);
            top.add(a); top.add(b); f.add(top, BorderLayout.NORTH); f.add(v);
            new javax.swing.Timer(16, e -> { long t = System.nanoTime(); double dt = Math.min(.2, (t - last) / 1e9); last = t; if (paused) return; owed = Math.min(owed + dt * speed.getValue(), 1); if (owed >= 1 && !line.isEmpty()) { owed = 0; beat(); } }).start();
            f.pack(); Dimension d = Toolkit.getDefaultToolkit().getScreenSize(); f.setSize(Math.min(f.getWidth(), d.width), Math.min(f.getHeight(), d.height - 40)); f.setLocationRelativeTo(null); f.setVisible(true); begin();
        }
    }

    // ================================================================== COMMANDS
    public static void main(String[] a) throws Exception {
        switch (a.length == 0 ? "window" : a[0]) {
            case "window" -> SwingUtilities.invokeLater(() -> new Player().open());
            case "test" -> { test(); if (bad > 0) System.exit(1); }
            case "experiment" -> { if (a.length > 2 && a[1].equals("--attempt") && a[2].equals("1")) attemptOne(); experiment(); }
            default -> System.out.println("""
                java IconosV2.java               the window
                java IconosV2.java test          the acceptance tests (a few minutes)
                java IconosV2.java experiment    the two doors, attempt two, and iconos-v2-report-2.txt (several minutes)
                java IconosV2.java experiment --attempt 1    attempt one again, exactly as it was""");
        }
    }
}
