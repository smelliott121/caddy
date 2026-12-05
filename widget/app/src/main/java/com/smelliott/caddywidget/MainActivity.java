package com.smelliott.caddywidget;

import android.app.Activity;
import android.app.AlertDialog;
import android.graphics.Typeface;
import android.graphics.drawable.GradientDrawable;
import android.os.Bundle;
import android.view.Gravity;
import android.view.View;
import android.view.Window;
import android.widget.LinearLayout;
import android.widget.ScrollView;
import android.widget.TextView;

/** The scorecard, plus starting a new round and sending it to Caddy. The widget does the rest. */
public class MainActivity extends Activity {

    private static final int BG = 0xFF0C2216, CARD = 0xFF143A26, TILE = 0xFF1B4A31, LINE = 0xFF24583B,
            WHITE = 0xFFFFFFFF, SOFT = 0xFF9FC2AC, DIM = 0xFF6F9480, GOLD = 0xFFE8C547,
            GOOD = 0xFF7FD69B, BOGEY = 0xFFF0A07A, DOUBLE = 0xFFFF7B6B;
    private static final Typeface HEAVY = Typeface.create("sans-serif-black", Typeface.NORMAL);
    private static final Typeface MED = Typeface.create("sans-serif-medium", Typeface.NORMAL);

    private LinearLayout root;

    @Override
    protected void onCreate(Bundle b) {
        super.onCreate(b);
        Window w = getWindow();
        w.setStatusBarColor(BG);
        w.setNavigationBarColor(BG);
        ScrollView sv = new ScrollView(this);
        sv.setBackgroundColor(BG);
        root = new LinearLayout(this);
        root.setOrientation(LinearLayout.VERTICAL);
        root.setPadding(dp(16), dp(28), dp(16), dp(28));
        sv.addView(root);
        setContentView(sv);
    }

    @Override
    protected void onResume() {
        super.onResume();
        build();
    }

    private void build() {
        root.removeAllViews();
        final Round r = Round.load(this);

        TextView kicker = text("CADDY STATS", 12, GOLD, MED);
        kicker.setLetterSpacing(0.18f);
        root.addView(kicker);

        // ---------- hero: score to par
        LinearLayout hero = card(CARD, 22);
        hero.setGravity(Gravity.CENTER_HORIZONTAL);
        String course = Round.NAMES[r.course] + (r.tee.isEmpty() ? "" : " · " + cap(r.tee) + " tees");
        hero.addView(center(text(course.toUpperCase(), 12, SOFT, MED)));
        String ps = Round.planStatus(this, r.course);
        hero.addView(center(text(ps.isEmpty() ? "No plan from Caddy yet" : ps, 12, ps.isEmpty() ? DIM : GOLD, null)));
        if (r.anyPlayed()) {
            int d = r.total() - r.parPlayed();
            hero.addView(center(text(Round.toPar(d), 64, d < 0 ? GOLD : WHITE, HEAVY)));
            hero.addView(center(text(r.total() + " thru " + r.playedCount() + "  ·  par " + r.parPlayed(), 15, SOFT, null)));
        } else {
            hero.addView(center(text("Ready", 48, WHITE, HEAVY)));
            hero.addView(center(text("Hole 1 · par " + r.par(0) + "  ·  tap in on the widget", 14, SOFT, null)));
        }
        root.addView(hero, lp(-1, -2, 12));

        // ---------- stat tiles
        int fir = 0, nf = 0, gir = 0, putts = 0, pen = 0, left = 0, right = 0, cm = 0, mk = 0, scr = 0, scrOf = 0, three = 0, in10 = 0, fpOf = 0;
        for (int i = 0; i < r.holes(); i++) {
            if (!r.played[i]) continue;
            if (r.par(i) >= 4 && r.drive[i] != Round.UNSET) { nf++; if (r.drive[i] == Round.FAIRWAY) fir++; }
            if (r.drive[i] == Round.LEFT) left++;
            if (r.drive[i] == Round.RIGHT) right++;
            if (r.gir(i)) gir++;
            else { scrOf++; if (r.scoreOf(i) <= r.par(i)) scr++; }
            if (r.puttsOf(i) >= 3) three++;
            putts += r.puttsOf(i);
            pen += r.pen[i];
            if (r.commit[i] >= 0) { mk++; if (r.commit[i] == 1) cm++; }
            if (r.gir(i) && r.first[i] != Round.UNSET) { fpOf++; if (r.first[i] <= Round.FP_10) in10++; }
        }
        if (r.anyPlayed()) {
            LinearLayout t1 = tileRow();
            t1.addView(tile(nf > 0 ? fir + "/" + nf : "–", "FAIRWAYS"), tileLp(0));
            t1.addView(tile(gir + "/" + r.playedCount(), "GREENS"), tileLp(8));
            t1.addView(tile(String.valueOf(putts), "PUTTS"), tileLp(8));
            root.addView(t1, lp(-1, -2, 10));
            LinearLayout t2 = tileRow();
            t2.addView(tile(scrOf > 0 ? scr + "/" + scrOf : "–", "UP & DOWN"), tileLp(0));
            t2.addView(tile(mk > 0 ? cm + "/" + mk : "–", "COMMITTED"), tileLp(8));
            t2.addView(tile(fpOf > 0 ? in10 + "/" + fpOf : "–", "INSIDE 10FT"), tileLp(8));
            root.addView(t2, lp(-1, -2, 8));
            String extra = (left + right > 0 ? "Off the tee: " + left + " left, " + right + " right" : "")
                    + (pen > 0 ? (left + right > 0 ? "  ·  " : "") + pen + " drop" + (pen > 1 ? "s" : "") : "")
                    + (three > 0 ? "  ·  " + three + " three-putt" + (three > 1 ? "s" : "") : "");
            if (!extra.isEmpty()) root.addView(center(text(extra, 13, SOFT, null)), lp(-1, -2, 8));
        }

        // ---------- scorecard
        LinearLayout sc = card(CARD, 18);
        sc.setPadding(dp(10), dp(12), dp(10), dp(12));
        TextView sct = text("SCORECARD", 12, GOLD, MED);
        sct.setLetterSpacing(0.15f);
        sct.setPadding(dp(4), 0, 0, dp(6));
        sc.addView(sct);
        TextView tip = text("Tap a hole to change it", 11, DIM, null);
        tip.setPadding(dp(4), 0, 0, dp(6));
        sc.addView(tip);
        sc.addView(row(true, false, 0, "Hole", "Par", "Score", "Putts", "1st", "Drive", "Green", "Com"));
        int half = r.holes() / 2;
        for (int i = 0; i < r.holes(); i++) {
            sc.addView(holeRow(r, i));
            if (i == half - 1 || i == r.holes() - 1) {
                int a = i == half - 1 ? 0 : half, s = 0, p = 0, pt = 0;
                boolean any = false;
                for (int k = a; k <= i; k++) { p += r.par(k); if (r.played[k]) { any = true; s += r.scoreOf(k); pt += r.puttsOf(k); } }
                sc.addView(row(false, true, 0, i == half - 1 ? "Out" : "In", String.valueOf(p),
                        any ? String.valueOf(s) : "", any ? String.valueOf(pt) : "", "", "", "", ""));
            }
        }
        root.addView(sc, lp(-1, -2, 14));

        // ---------- actions
        TextView send = button("Send round to Caddy", true);
        send.setOnClickListener(v -> SendActivity.send(this, r));
        root.addView(send, lp(-1, dp(54), 16));
        TextView share = button("Share round as text", false);
        share.setOnClickListener(v -> {
            if (!r.anyPlayed()) { android.widget.Toast.makeText(this, "No holes played yet", android.widget.Toast.LENGTH_SHORT).show(); return; }
            android.content.Intent si = new android.content.Intent(android.content.Intent.ACTION_SEND)
                    .setType("text/plain").putExtra(android.content.Intent.EXTRA_TEXT, r.shareText(this));
            startActivity(android.content.Intent.createChooser(si, "Share round"));
        });
        root.addView(share, lp(-1, dp(50), 10));

        LinearLayout nr = new LinearLayout(this);
        nr.setOrientation(LinearLayout.HORIZONTAL);
        for (int c = 0; c < Round.KEYS.length; c++) {
            final int course2 = c;
            TextView nb = button("New round\n" + Round.NAMES[c], false);
            nb.setTextSize(14);
            nb.setOnClickListener(v -> {
                if (!r.anyPlayed()) { start(course2); return; }
                new AlertDialog.Builder(this)
                        .setMessage("Start a new round? This one is cleared, so send it to Caddy first if you want to keep it.")
                        .setPositiveButton("New round", (dlg, x) -> start(course2))
                        .setNegativeButton("Cancel", null)
                        .show();
            });
            LinearLayout.LayoutParams p = new LinearLayout.LayoutParams(0, dp(60), 1);
            if (c > 0) p.leftMargin = dp(10);
            nr.addView(nb, p);
        }
        root.addView(nr, lp(-1, -2, 10));

        TextView help = text("Each hole: drive, commit, where the approach finished, then NEXT HOLE. Grey numbers count as par and "
                + "2 putts. DROP adds the penalty shot. In Caddy, tap \"Send plan to widget\" before you play for the tee club "
                + "and aim on every hole. The last hole's button sends the round to Caddy.", 12, DIM, null);
        help.setLineSpacing(0, 1.25f);
        root.addView(help, lp(-1, -2, 18));
    }

    private void start(int course) {
        Round fresh = Round.fresh(course);
        fresh.tee = Round.planTee(this, course);  // starting a new round mustn't lose the plan's tees
        Round.save(this, fresh);
        GolfWidget.draw(this);
        build();
    }

    // ---------------------------------------------------------------- scorecard rows

    private View holeRow(Round r, int i) {
        int bg = i % 2 == 0 ? 0 : 0x14FFFFFF;
        if (!r.played[i]) {
            View e = row(false, false, bg, String.valueOf(i + 1), String.valueOf(r.par(i)), "·", "", "", "", "", "");
            e.setOnClickListener(v -> editHole(r, i));
            return e;
        }
        String d = r.drive[i] == Round.LEFT ? "◀" : r.drive[i] == Round.RIGHT ? "▶" : r.drive[i] == Round.FAIRWAY ? "●" : "";
        String[] gn = {"●", "Short", "Long", "◀", "▶"};
        String g = r.green[i] != Round.UNSET ? gn[r.green[i]] : (r.gir(i) ? "●" : "");
        String c = r.commit[i] == 1 ? "✓" : r.commit[i] == 0 ? "✗" : "";
        String sc = r.scoreOf(i) + (r.pen[i] > 0 ? "•" : "");
        String fp = r.first[i] != Round.UNSET ? Round.FP_LABELS[r.first[i]] : "";
        LinearLayout row = row(false, false, bg, String.valueOf(i + 1), String.valueOf(r.par(i)), sc,
                String.valueOf(r.puttsOf(i)), fp, d, g, c);
        row.setOnClickListener(v -> editHole(r, i));
        // Score colour: under par gold in a circle, par white, bogey orange, double or worse red.
        TextView st = (TextView) row.getChildAt(2);
        int diff = r.scoreOf(i) - r.par(i);
        st.setTextColor(diff < 0 ? GOLD : diff == 0 ? WHITE : diff == 1 ? BOGEY : DOUBLE);
        st.setTypeface(HEAVY);
        if (diff < 0) {
            GradientDrawable o = new GradientDrawable();
            o.setShape(GradientDrawable.OVAL);
            o.setStroke(dp(2), GOLD);
            st.setBackground(o);
        }
        ((TextView) row.getChildAt(4)).setTextColor(SOFT);
        ((TextView) row.getChildAt(5)).setTextColor(r.drive[i] == Round.FAIRWAY ? GOOD : BOGEY);
        ((TextView) row.getChildAt(6)).setTextColor(g.equals("●") ? GOOD : BOGEY);
        ((TextView) row.getChildAt(7)).setTextColor(r.commit[i] == 1 ? GOOD : BOGEY);
        return row;
    }

    // ---------------------------------------------------------------- edit a hole

    private void editHole(Round r, int i) {
        final int[] sc = {r.scoreOf(i)}, pt = {r.puttsOf(i)}, pen = {r.pen[i]},
                dr = {r.drive[i]}, gr = {r.green[i]}, cmt = {r.commit[i]}, fp = {r.first[i]};
        LinearLayout box = new LinearLayout(this);
        box.setOrientation(LinearLayout.VERTICAL);
        box.setPadding(dp(18), dp(8), dp(18), 0);
        box.setBackgroundColor(BG);
        box.addView(stepper("Score", sc, 1));
        box.addView(stepper("Putts", pt, 0));
        box.addView(stepper("Drops", pen, 0));
        if (r.par(i) >= 4) box.addView(choice("Drive", dr, new int[]{Round.LEFT, Round.FAIRWAY, Round.RIGHT}, new String[]{"◀ Left", "Fairway", "Right ▶"}));
        box.addView(choice("Green", gr, new int[]{0, 1, 2, 3, 4}, new String[]{"On", "Short", "Long", "◀", "▶"}));
        box.addView(choice("1st putt", fp, new int[]{0, 1, 2, 3}, new String[]{"Tap", "<10", "10-30", "30+"}));
        box.addView(choice("Committed", cmt, new int[]{1, 0}, new String[]{"✓ Yes", "✗ No"}));
        ScrollView sv = new ScrollView(this);
        sv.addView(box);
        new AlertDialog.Builder(this, android.R.style.Theme_DeviceDefault_Dialog_Alert)
                .setTitle("Hole " + (i + 1) + " · par " + r.par(i))
                .setView(sv)
                .setPositiveButton("Save", (dlg, x) -> {
                    r.score[i] = sc[0]; r.putts[i] = pt[0]; r.pen[i] = pen[0];
                    r.drive[i] = dr[0]; r.green[i] = gr[0]; r.commit[i] = cmt[0]; r.first[i] = fp[0];
                    r.played[i] = true;
                    Round.save(this, r);
                    GolfWidget.draw(this);
                    build();
                })
                .setNeutralButton(r.played[i] ? "Clear hole" : "Cancel", (dlg, x) -> {
                    if (!r.played[i]) return;
                    r.score[i] = 0; r.putts[i] = -1; r.pen[i] = 0; r.drive[i] = Round.UNSET; r.green[i] = Round.UNSET;
                    r.commit[i] = -1; r.first[i] = Round.UNSET; r.played[i] = false;
                    Round.save(this, r);
                    GolfWidget.draw(this);
                    build();
                })
                .setNegativeButton("Cancel", null)
                .show();
    }

    private View stepper(String label, int[] val, int min) {
        LinearLayout l = editRow(label);
        TextView v = text(String.valueOf(val[0]), 20, WHITE, HEAVY);
        v.setGravity(Gravity.CENTER);
        TextView dn = pill("−", false), up = pill("+", false);
        dn.setOnClickListener(x -> { val[0] = Math.max(min, val[0] - 1); v.setText(String.valueOf(val[0])); });
        up.setOnClickListener(x -> { val[0]++; v.setText(String.valueOf(val[0])); });
        l.addView(dn, new LinearLayout.LayoutParams(dp(48), dp(40)));
        l.addView(v, new LinearLayout.LayoutParams(dp(56), dp(40)));
        l.addView(up, new LinearLayout.LayoutParams(dp(48), dp(40)));
        return l;
    }

    /** A row of options; tapping the selected one again clears it. */
    private View choice(String label, int[] val, int[] values, String[] names) {
        final int unset = label.equals("Committed") ? -1 : Round.UNSET;
        LinearLayout outer = new LinearLayout(this);
        outer.setOrientation(LinearLayout.VERTICAL);
        outer.setPadding(0, dp(6), 0, dp(4));
        outer.addView(text(label.toUpperCase(), 11, SOFT, MED));
        LinearLayout l = new LinearLayout(this);
        l.setOrientation(LinearLayout.HORIZONTAL);
        TextView[] pills = new TextView[values.length];
        Runnable paint = () -> {
            for (int k = 0; k < values.length; k++) restyle(pills[k], val[0] == values[k]);
        };
        for (int k = 0; k < values.length; k++) {
            final int v = values[k];
            pills[k] = pill(names[k], false);
            pills[k].setTextSize(13);
            pills[k].setOnClickListener(x -> { val[0] = val[0] == v ? unset : v; paint.run(); });
            LinearLayout.LayoutParams p = new LinearLayout.LayoutParams(0, dp(40), 1);
            if (k > 0) p.leftMargin = dp(6);
            l.addView(pills[k], p);
        }
        paint.run();
        outer.addView(l);
        return outer;
    }

    private LinearLayout editRow(String label) {
        LinearLayout l = new LinearLayout(this);
        l.setOrientation(LinearLayout.HORIZONTAL);
        l.setGravity(Gravity.CENTER_VERTICAL);
        l.setPadding(0, dp(6), 0, dp(6));
        TextView t = text(label.toUpperCase(), 11, SOFT, MED);
        l.addView(t, new LinearLayout.LayoutParams(0, -2, 1));
        return l;
    }

    private TextView pill(String s, boolean on) {
        TextView b = text(s, 18, WHITE, MED);
        b.setGravity(Gravity.CENTER);
        restyle(b, on);
        b.setClickable(true);
        return b;
    }

    private void restyle(TextView b, boolean on) {
        b.setBackground(round(on ? GOLD : TILE, 12));
        b.setTextColor(on ? 0xFF12301F : WHITE);
    }

    private LinearLayout row(boolean head, boolean subtotal, int bg, String... cells) {
        LinearLayout l = new LinearLayout(this);
        l.setOrientation(LinearLayout.HORIZONTAL);
        l.setGravity(Gravity.CENTER_VERTICAL);
        l.setPadding(0, dp(subtotal ? 7 : 4), 0, dp(subtotal ? 7 : 4));
        if (subtotal) l.setBackground(round(LINE, 10));
        else if (bg != 0) l.setBackground(round(bg, 8));
        float[] w = {0.8f, 0.7f, 0f, 0.9f, 0.9f, 0.9f, 1.2f, 0.8f};
        for (int k = 0; k < cells.length; k++) {
            TextView t = text(cells[k], head ? 11 : (k == 4 || k == 6 ? 13 : 15), head ? DIM : subtotal ? GOLD : (k < 2 ? SOFT : WHITE),
                    head || subtotal ? MED : null);
            t.setGravity(Gravity.CENTER);
            if (head) t.setLetterSpacing(0.06f);
            LinearLayout.LayoutParams p;
            if (k == 2) {
                // Fixed square cell so a birdie circle stays round.
                p = new LinearLayout.LayoutParams(dp(head ? 46 : 30), head ? -2 : dp(30));
                if (!head) { p.leftMargin = dp(8); p.rightMargin = dp(8); }
                t.setPadding(0, 0, 0, 0);
            } else {
                p = new LinearLayout.LayoutParams(0, -2, w[k]);
            }
            l.addView(t, p);
        }
        return l;
    }

    // ---------------------------------------------------------------- pieces

    private LinearLayout tileRow() {
        LinearLayout l = new LinearLayout(this);
        l.setOrientation(LinearLayout.HORIZONTAL);
        return l;
    }

    private LinearLayout.LayoutParams tileLp(int leftMarginDp) {
        LinearLayout.LayoutParams p = new LinearLayout.LayoutParams(0, -2, 1);
        p.leftMargin = dp(leftMarginDp);
        return p;
    }

    private View tile(String value, String label) {
        LinearLayout t = card(TILE, 16);
        t.setGravity(Gravity.CENTER_HORIZONTAL);
        t.setPadding(dp(6), dp(12), dp(6), dp(12));
        t.addView(center(text(value, 24, WHITE, HEAVY)));
        TextView l = center(text(label, 10, SOFT, MED));
        l.setLetterSpacing(0.12f);
        t.addView(l);
        return t;
    }

    private LinearLayout card(int color, int radiusDp) {
        LinearLayout l = new LinearLayout(this);
        l.setOrientation(LinearLayout.VERTICAL);
        l.setPadding(dp(16), dp(18), dp(16), dp(18));
        l.setBackground(round(color, radiusDp));
        return l;
    }

    private GradientDrawable round(int color, int radiusDp) {
        GradientDrawable g = new GradientDrawable();
        g.setColor(color);
        g.setCornerRadius(dp(radiusDp));
        return g;
    }

    private TextView text(String s, int sp, int color, Typeface tf) {
        TextView t = new TextView(this);
        t.setText(s);
        t.setTextSize(sp);
        t.setTextColor(color);
        t.setIncludeFontPadding(false);
        t.setPadding(0, dp(2), 0, dp(2));
        if (tf != null) t.setTypeface(tf);
        return t;
    }

    private TextView center(TextView t) {
        t.setGravity(Gravity.CENTER);
        t.setLayoutParams(new LinearLayout.LayoutParams(-1, -2));
        return t;
    }

    private TextView button(String s, boolean primary) {
        TextView b = text(s, 16, primary ? 0xFF12301F : WHITE, MED);
        b.setGravity(Gravity.CENTER);
        GradientDrawable g = round(primary ? GOLD : CARD, 16);
        if (!primary) g.setStroke(dp(1), LINE);
        b.setBackground(g);
        b.setClickable(true);
        b.setFocusable(true);
        return b;
    }

    private LinearLayout.LayoutParams lp(int w, int h, int topDp) {
        LinearLayout.LayoutParams p = new LinearLayout.LayoutParams(w, h);
        p.topMargin = dp(topDp);
        return p;
    }

    private static String cap(String s) { return s.isEmpty() ? s : Character.toUpperCase(s.charAt(0)) + s.substring(1); }

    private int dp(int v) { return Math.round(v * getResources().getDisplayMetrics().density); }
}
