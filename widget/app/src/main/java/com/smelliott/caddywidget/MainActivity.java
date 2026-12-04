package com.smelliott.caddywidget;

import android.app.Activity;
import android.app.AlertDialog;
import android.graphics.Typeface;
import android.os.Bundle;
import android.view.Gravity;
import android.widget.Button;
import android.widget.LinearLayout;
import android.widget.ScrollView;
import android.widget.TextView;

/** The scorecard, plus starting a new round and sending it to Caddy. The widget does the rest. */
public class MainActivity extends Activity {

    private static final int WHITE = 0xFFFFFFFF, SOFT = 0xFF9FC2AC, GOLD = 0xFFE8C547;
    private LinearLayout root;

    @Override
    protected void onCreate(Bundle b) {
        super.onCreate(b);
        ScrollView sv = new ScrollView(this);
        root = new LinearLayout(this);
        root.setOrientation(LinearLayout.VERTICAL);
        root.setPadding(dp(18), dp(36), dp(18), dp(24));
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

        root.addView(text("Caddy Stats", 24, WHITE, true));
        String head = Round.NAMES[r.course] + (r.course == 1 ? " (two loops)" : "");
        if (r.anyPlayed()) head += " · " + r.total() + " (" + Round.toPar(r.total() - r.parPlayed()) + ") thru " + r.playedCount();
        root.addView(text(head, 15, SOFT, false));

        // Scorecard
        LinearLayout card = new LinearLayout(this);
        card.setOrientation(LinearLayout.VERTICAL);
        card.setPadding(0, dp(14), 0, dp(6));
        card.addView(row(true, "Hole", "Par", "Score", "Putts", "Drive", "Green", "Com", "Drop"));
        int fir = 0, nf = 0, gir = 0, putts = 0, pen = 0, left = 0, right = 0, cm = 0, mk = 0;
        for (int i = 0; i < r.holes(); i++) {
            if (!r.played[i]) {
                card.addView(row(false, String.valueOf(i + 1), String.valueOf(r.par(i)), "–", "", "", "", "", ""));
                continue;
            }
            String d = r.drive[i] == Round.LEFT ? "Left" : r.drive[i] == Round.RIGHT ? "Right"
                    : r.drive[i] == Round.FAIRWAY ? "Fwy" : "";
            String[] gn = {"✓", "Short", "Long", "Left", "Right"};
            String g = r.green[i] != Round.UNSET ? gn[r.green[i]] : (r.gir(i) ? "✓" : "");
            card.addView(row(false, String.valueOf(i + 1), String.valueOf(r.par(i)), String.valueOf(r.scoreOf(i)),
                    String.valueOf(r.puttsOf(i)), d, g, r.commit[i] == 1 ? "✓" : r.commit[i] == 0 ? "✗" : "",
                    r.pen[i] > 0 ? String.valueOf(r.pen[i]) : ""));
            if (r.commit[i] >= 0) { mk++; if (r.commit[i] == 1) cm++; }
            if (r.par(i) >= 4 && r.drive[i] != Round.UNSET) { nf++; if (r.drive[i] == Round.FAIRWAY) fir++; }
            if (r.drive[i] == Round.LEFT) left++;
            if (r.drive[i] == Round.RIGHT) right++;
            if (r.gir(i)) gir++;
            putts += r.puttsOf(i);
            pen += r.pen[i];
        }
        root.addView(card);

        if (r.anyPlayed()) {
            String s = (nf > 0 ? "Fairways " + fir + "/" + nf + " · " : "") + "Greens " + gir + "/" + r.playedCount()
                    + " · Putts " + putts + (pen > 0 ? " · Drops " + pen : "")
                    + (left + right > 0 ? "\nMissed off the tee: " + left + " left, " + right + " right" : "")
                    + (mk > 0 ? "\nCommitted on " + cm + " of " + mk + " holes" : "");
            root.addView(text(s, 15, WHITE, false));
        }

        Button send = button("Send round to Caddy", true);
        send.setOnClickListener(v -> SendActivity.send(this, r));
        root.addView(send);

        for (int c = 0; c < Round.KEYS.length; c++) {
            final int course = c;
            Button nb = button("New round: " + Round.NAMES[c] + (c == 1 ? " (18)" : ""), false);
            nb.setOnClickListener(v -> {
                if (!r.anyPlayed()) { start(course); return; }
                new AlertDialog.Builder(this)
                        .setMessage("Start a new round? This one is cleared, so send it to Caddy first if you want to keep it.")
                        .setPositiveButton("New round", (dlg, w) -> start(course))
                        .setNegativeButton("Cancel", null)
                        .show();
            });
            root.addView(nb);
        }

        root.addView(text("On each hole: tap where the drive went, whether you committed to the swing, and where the approach finished "
                + "(✓ on the green, or the side it missed). Fix score and putts if they weren't par and two, then NEXT HOLE. "
                + "Grey numbers count as par and 2 putts. DROP adds the penalty shot to your score. "
                + "In Caddy, tap \"Send plan to widget\" before you play to get the tee club and aim on each hole. "
                + "On the last hole the button sends the round to Caddy.", 13, SOFT, false));
    }

    private void start(int course) {
        Round.save(this, Round.fresh(course));
        GolfWidget.draw(this);
        build();
    }

    private LinearLayout row(boolean head, String... cells) {
        LinearLayout l = new LinearLayout(this);
        l.setOrientation(LinearLayout.HORIZONTAL);
        l.setPadding(0, dp(3), 0, dp(3));
        float[] w = {0.9f, 0.8f, 1.1f, 1.1f, 1.1f, 1.3f, 0.9f, 0.9f};
        for (int k = 0; k < cells.length; k++) {
            TextView t = text(cells[k], 12, head ? SOFT : WHITE, head);
            t.setGravity(Gravity.CENTER);
            l.addView(t, new LinearLayout.LayoutParams(0, -2, w[k]));
        }
        return l;
    }

    private TextView text(String s, int sp, int color, boolean bold) {
        TextView t = new TextView(this);
        t.setText(s);
        t.setTextSize(sp);
        t.setTextColor(color);
        t.setPadding(0, dp(4), 0, dp(4));
        if (bold) t.setTypeface(Typeface.DEFAULT_BOLD);
        return t;
    }

    private Button button(String s, boolean primary) {
        Button btn = new Button(this);
        btn.setText(s);
        btn.setAllCaps(false);
        btn.setTextColor(primary ? 0xFF12301F : WHITE);
        btn.setBackgroundColor(primary ? GOLD : 0xFF2E5A3E);
        LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(-1, dp(50));
        lp.topMargin = dp(10);
        btn.setLayoutParams(lp);
        return btn;
    }

    private int dp(int v) { return Math.round(v * getResources().getDisplayMetrics().density); }
}
