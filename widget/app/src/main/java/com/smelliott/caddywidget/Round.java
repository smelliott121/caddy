package com.smelliott.caddywidget;

import android.content.Context;
import android.content.SharedPreferences;
import android.net.Uri;

import org.json.JSONArray;
import org.json.JSONObject;

/**
 * One round being tapped in. Untouched holes show par and 2 putts as defaults,
 * so a par with two putts is just "next hole".
 */
final class Round {
    static final String CADDY_URL = "https://smelliott121.github.io/caddy/";

    /** Course keys match Caddy's, so a sent round lands on the right course. */
    static final String[] KEYS = {"mielles", "wheatlands"};
    static final String[] NAMES = {"Les Mielles", "Wheatlands"};
    static final int[][] PARS = {
            {5, 5, 4, 4, 4, 3, 4, 3, 4, 3, 4, 4, 3, 5, 4, 4, 3, 4},
            {3, 3, 3, 3, 3, 3, 3, 3, 3, 3, 3, 3, 3, 3, 3, 3, 3, 3}  // two loops of nine
    };

    static final int UNSET = -9, LEFT = -1, FAIRWAY = 0, RIGHT = 1;
    /** Where the approach finished: on the green, or the side it missed. */
    static final int G_HIT = 0, G_SHORT = 1, G_LONG = 2, G_LEFT = 3, G_RIGHT = 4;
    static final String[] G_CODES = {"H", "S", "Lo", "L", "R"};
    /** Length of the first putt: tap-in, inside 10ft, 10-30ft, over 30ft. */
    static final int FP_TAP = 0, FP_10 = 1, FP_30 = 2, FP_LONG = 3;
    static final String[] FP_CODES = {"T", "10", "30", "L"};
    static final String[] FP_LABELS = {"tap", "<10", "<30", "30+"};

    int course;
    int hole;           // 0-based
    long id;
    int[] score, putts, pen, drive, green, commit, first;  // commit: 1 yes, 0 no, -1 not marked
    String tee = "";
    boolean[] played;

    static Round fresh(int course) {
        Round r = new Round();
        r.course = course;
        r.id = System.currentTimeMillis();
        int n = PARS[course].length;
        r.score = new int[n];
        r.putts = new int[n];
        r.pen = new int[n];
        r.drive = new int[n];
        r.played = new boolean[n];
        r.green = new int[n];
        r.commit = new int[n];
        r.first = new int[n];
        for (int i = 0; i < n; i++) { r.putts[i] = -1; r.drive[i] = UNSET; r.green[i] = UNSET; r.commit[i] = -1; r.first[i] = UNSET; }
        return r;
    }

    int holes() { return PARS[course].length; }
    int par(int i) { return PARS[course][i]; }
    boolean scoreSet(int i) { return score[i] > 0; }
    boolean puttsSet(int i) { return putts[i] >= 0; }
    int scoreOf(int i) { return scoreSet(i) ? score[i] : par(i); }
    int puttsOf(int i) { return puttsSet(i) ? putts[i] : 2; }
    /** Your GREEN tap if you made one, otherwise worked out from score and putts. */
    boolean gir(int i) { return green[i] != UNSET ? green[i] == G_HIT : scoreOf(i) - puttsOf(i) <= par(i) - 2; }

    int playedCount() { int n = 0; for (boolean b : played) if (b) n++; return n; }
    boolean anyPlayed() { return playedCount() > 0; }

    int total() { int t = 0; for (int i = 0; i < holes(); i++) if (played[i]) t += scoreOf(i); return t; }
    int parPlayed() { int t = 0; for (int i = 0; i < holes(); i++) if (played[i]) t += par(i); return t; }

    static String toPar(int d) { return d == 0 ? "E" : (d > 0 ? "+" + d : String.valueOf(d)); }

    // ---------------------------------------------------------------- storage

    private static SharedPreferences prefs(Context c) {
        return c.getApplicationContext().getSharedPreferences("round", Context.MODE_PRIVATE);
    }

    static synchronized Round load(Context c) {
        String js = prefs(c).getString("round", null);
        if (js != null) {
            try {
                JSONObject o = new JSONObject(js);
                Round r = fresh(o.getInt("course"));
                r.hole = o.getInt("hole");
                r.id = o.getLong("id");
                read(o.getJSONArray("score"), r.score);
                read(o.getJSONArray("putts"), r.putts);
                read(o.getJSONArray("pen"), r.pen);
                read(o.getJSONArray("drive"), r.drive);
                if (o.has("green")) read(o.getJSONArray("green"), r.green);
                if (o.has("commit")) read(o.getJSONArray("commit"), r.commit);
                if (o.has("first")) read(o.getJSONArray("first"), r.first);
                r.tee = o.optString("tee", "");
                JSONArray p = o.getJSONArray("played");
                for (int i = 0; i < r.played.length && i < p.length(); i++) r.played[i] = p.getBoolean(i);
                r.hole = Math.max(0, Math.min(r.holes() - 1, r.hole));
                return r;
            } catch (Exception ignored) { }
        }
        return fresh(0);
    }

    private static void read(JSONArray a, int[] out) throws Exception {
        for (int i = 0; i < out.length && i < a.length(); i++) out[i] = a.getInt(i);
    }

    static synchronized void save(Context c, Round r) {
        try {
            JSONObject o = new JSONObject();
            o.put("course", r.course);
            o.put("hole", r.hole);
            o.put("id", r.id);
            o.put("score", arr(r.score));
            o.put("putts", arr(r.putts));
            o.put("pen", arr(r.pen));
            o.put("drive", arr(r.drive));
            o.put("green", arr(r.green));
            o.put("commit", arr(r.commit));
            o.put("first", arr(r.first));
            o.put("tee", r.tee);
            JSONArray p = new JSONArray();
            for (boolean b : r.played) p.put(b);
            o.put("played", p);
            prefs(c).edit().putString("round", o.toString()).commit();
        } catch (Exception ignored) { }
    }

    private static JSONArray arr(int[] a) {
        JSONArray j = new JSONArray();
        for (int v : a) j.put(v);
        return j;
    }

    // ---------------------------------------------------------------- Caddy's plan

    /** Saves the plan sent from Caddy: {c, tee, par[], h[]} with one line per hole. */
    static void savePlan(Context c, String json) {
        prefs(c).edit().putString("plan", json).commit();
    }

    /** "Plan: Blue tees · sent 08:12" for this course, or "" when Caddy hasn't sent one. */
    static String planStatus(Context c, int course) {
        try {
            JSONObject o = new JSONObject(prefs(c).getString("plan", "{}"));
            if (!KEYS[course].equals(o.optString("c"))) return "";
            String tee = o.optString("tee", "");
            long ts = o.optLong("ts", 0);
            String when = "";
            if (ts > 0) {
                java.util.Calendar a = java.util.Calendar.getInstance(), b = java.util.Calendar.getInstance();
                b.setTimeInMillis(ts);
                boolean today = a.get(java.util.Calendar.YEAR) == b.get(java.util.Calendar.YEAR)
                        && a.get(java.util.Calendar.DAY_OF_YEAR) == b.get(java.util.Calendar.DAY_OF_YEAR);
                when = " · sent " + new java.text.SimpleDateFormat(today ? "HH:mm" : "d MMM HH:mm", java.util.Locale.UK).format(new java.util.Date(ts));
            }
            return "Plan: " + (tee.isEmpty() ? "" : Character.toUpperCase(tee.charAt(0)) + tee.substring(1) + " tees") + when;
        } catch (Exception e) {
            return "";
        }
    }

    /** The whole round as plain text, for sharing. */
    String shareText(Context c) {
        StringBuilder b = new StringBuilder();
        int d = total() - parPlayed();
        b.append("Caddy Stats round: ").append(NAMES[course]);
        if (!tee.isEmpty()) b.append(" (").append(tee).append(" tees)");
        b.append("\n").append(total()).append(" (").append(toPar(d)).append(") thru ").append(playedCount())
                .append(", par ").append(parPlayed()).append("\n\n");
        String[] gn = {"on", "short", "long", "left", "right"};
        int fir = 0, nf = 0, gir = 0, putts = 0, cm = 0, mk = 0, in10 = 0, onGreens = 0;
        for (int i = 0; i < holes(); i++) {
            if (!played[i]) continue;
            b.append(i + 1).append(" (par ").append(par(i)).append("): ").append(scoreOf(i))
                    .append(", ").append(puttsOf(i)).append(" putt").append(puttsOf(i) == 1 ? "" : "s");
            if (first[i] != UNSET) b.append(" (first ").append(FP_LABELS[first[i]]).append(first[i] == FP_TAP ? "" : "ft").append(")");
            if (drive[i] != UNSET) b.append(", drive ").append(drive[i] == FAIRWAY ? "fairway" : drive[i] == LEFT ? "left" : "right");
            if (green[i] != UNSET) b.append(", green ").append(gn[green[i]]);
            else if (gir(i)) b.append(", GIR");
            if (commit[i] >= 0) b.append(commit[i] == 1 ? ", committed" : ", not committed");
            if (pen[i] > 0) b.append(", ").append(pen[i]).append(" drop").append(pen[i] > 1 ? "s" : "");
            b.append("\n");
            if (par(i) >= 4 && drive[i] != UNSET) { nf++; if (drive[i] == FAIRWAY) fir++; }
            if (gir(i)) { gir++; if (first[i] != UNSET) { onGreens++; if (first[i] <= FP_10) in10++; } }
            putts += puttsOf(i);
            if (commit[i] >= 0) { mk++; if (commit[i] == 1) cm++; }
        }
        b.append("\nFairways ").append(fir).append("/").append(nf).append(", greens ").append(gir).append("/").append(playedCount())
                .append(", putts ").append(putts);
        if (onGreens > 0) b.append(", inside 10ft on ").append(in10).append(" of ").append(onGreens).append(" greens");
        if (mk > 0) b.append(", committed ").append(cm).append("/").append(mk);
        String ps = planStatus(c, course);
        if (!ps.isEmpty()) b.append("\n").append(ps);
        return b.toString();
    }

    /** The tees on the last plan Caddy sent for this course, or "". */
    static String planTee(Context c, int course) {
        try {
            JSONObject o = new JSONObject(prefs(c).getString("plan", "{}"));
            return KEYS[course].equals(o.optString("c")) ? o.optString("tee", "") : "";
        } catch (Exception e) {
            return "";
        }
    }

    /** Caddy's tee club, aim and plays-like for hole i of this round, or "" if there's no plan for this course. */
    String planLine(Context c, int i) {
        try {
            JSONObject o = new JSONObject(prefs(c).getString("plan", "{}"));
            if (!KEYS[course].equals(o.optString("c"))) return "";
            JSONArray h = o.getJSONArray("h");
            return i < h.length() ? h.getString(i) : "";
        } catch (Exception e) {
            return "";
        }
    }

    // ---------------------------------------------------------------- send to Caddy

    /** Link that opens Caddy and saves this round: #round={json}. */
    String caddyLink() {
        try {
            JSONObject o = new JSONObject();
            o.put("v", 1);
            o.put("id", id);
            o.put("c", KEYS[course]);
            o.put("tee", tee);
            JSONArray h = new JSONArray();
            for (int i = 0; i < holes(); i++) {
                if (!played[i]) continue;
                JSONArray x = new JSONArray();
                x.put(i + 1);
                x.put(scoreOf(i));
                x.put(puttsOf(i));
                x.put(pen[i]);
                x.put(drive[i] == LEFT ? "L" : drive[i] == RIGHT ? "R" : drive[i] == FAIRWAY ? "F" : "");
                x.put(green[i] == UNSET ? "" : G_CODES[green[i]]);
                if (commit[i] < 0) x.put(JSONObject.NULL); else x.put(commit[i]);
                x.put(first[i] == UNSET ? "" : FP_CODES[first[i]]);
                h.put(x);
            }
            o.put("h", h);
            return CADDY_URL + "#round=" + Uri.encode(o.toString());
        } catch (Exception e) {
            return CADDY_URL;
        }
    }
}
