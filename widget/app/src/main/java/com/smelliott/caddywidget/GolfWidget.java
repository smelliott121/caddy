package com.smelliott.caddywidget;

import android.app.PendingIntent;
import android.appwidget.AppWidgetManager;
import android.appwidget.AppWidgetProvider;
import android.content.ComponentName;
import android.content.Context;
import android.content.Intent;
import android.widget.RemoteViews;

/** The quick-tap stats widget. Every button is handled here without opening anything. */
public class GolfWidget extends AppWidgetProvider {

    static final String P = "com.smelliott.caddywidget.";
    static final String PREV = P + "PREV", SKIP = P + "SKIP", NEXT = P + "NEXT",
            S_UP = P + "S_UP", S_DN = P + "S_DN", P_UP = P + "P_UP", P_DN = P + "P_DN",
            DROP = P + "DROP", D_L = P + "D_L", D_F = P + "D_F", D_R = P + "D_R",
            C_Y = P + "C_Y", C_N = P + "C_N", G_ = P + "G_", F_ = P + "F_";

    private static final int WHITE = 0xFFFFFFFF, GREY = 0xFF7F9C8B, INK = 0xFF12301F;

    @Override
    public void onUpdate(Context ctx, AppWidgetManager mgr, int[] ids) {
        draw(ctx);
    }

    @Override
    public void onReceive(Context ctx, Intent intent) {
        String a = intent.getAction();
        if (a == null || !a.startsWith(P)) {
            super.onReceive(ctx, intent);
            return;
        }
        Round r = Round.load(ctx);
        int i = r.hole, last = r.holes() - 1;
        switch (a) {
            case PREV: r.hole = Math.max(0, i - 1); break;
            case SKIP: r.hole = Math.min(last, i + 1); break;
            case NEXT: r.played[i] = true; r.hole = Math.min(last, i + 1); break;
            case S_UP: r.score[i] = r.scoreOf(i) + 1; r.played[i] = true; break;
            case S_DN: r.score[i] = Math.max(1, r.scoreOf(i) - 1); r.played[i] = true; break;
            case P_UP: r.putts[i] = r.puttsOf(i) + 1; r.played[i] = true; break;
            case P_DN: r.putts[i] = Math.max(0, r.puttsOf(i) - 1); r.played[i] = true; break;
            // DROP cycles 0-1-2-3-0. A drop is a penalty shot, so the score moves with it.
            case DROP: {
                int nw = (r.pen[i] + 1) % 4;
                r.score[i] = Math.max(1, r.scoreOf(i) + nw - r.pen[i]);
                r.pen[i] = nw;
                r.played[i] = true;
                break;
            }
            case C_Y: r.commit[i] = r.commit[i] == 1 ? -1 : 1; r.played[i] = true; break;
            case C_N: r.commit[i] = r.commit[i] == 0 ? -1 : 0; r.played[i] = true; break;
            case D_L: toggleDrive(r, i, Round.LEFT); break;
            case D_F: toggleDrive(r, i, Round.FAIRWAY); break;
            case D_R: toggleDrive(r, i, Round.RIGHT); break;
            default:
                if (a.startsWith(F_)) {
                    int f = Integer.parseInt(a.substring(F_.length()));
                    r.first[i] = r.first[i] == f ? Round.UNSET : f;
                    r.played[i] = true;
                } else if (a.startsWith(G_)) {
                    int g = Integer.parseInt(a.substring(G_.length()));
                    r.green[i] = r.green[i] == g ? Round.UNSET : g;
                    r.played[i] = true;
                }
        }
        Round.save(ctx, r);
        draw(ctx);
    }

    private static void toggleDrive(Round r, int i, int d) {
        r.drive[i] = r.drive[i] == d ? Round.UNSET : d;
        r.played[i] = true;
    }

    // ------------------------------------------------------------------ drawing

    static int[] allIds(Context ctx) {
        AppWidgetManager mgr = AppWidgetManager.getInstance(ctx);
        int[] a = mgr.getAppWidgetIds(new ComponentName(ctx, GolfWidget.class));
        int[] b = mgr.getAppWidgetIds(new ComponentName(ctx, CoverGolfWidget.class));
        if (a == null) a = new int[0];
        if (b == null) b = new int[0];
        int[] all = new int[a.length + b.length];
        System.arraycopy(a, 0, all, 0, a.length);
        System.arraycopy(b, 0, all, a.length, b.length);
        return all;
    }

    static void draw(Context ctx) {
        int[] ids = allIds(ctx);
        if (ids.length == 0) return;
        Round r = Round.load(ctx);
        int i = r.hole, par = r.par(i);
        boolean last = i == r.holes() - 1;
        RemoteViews v = new RemoteViews(ctx.getPackageName(), R.layout.widget_golf);

        v.setTextViewText(R.id.hole, "HOLE " + (i + 1) + " · PAR " + par);
        String plan = r.planLine(ctx, i);
        v.setTextViewText(R.id.plan, plan);
        v.setViewVisibility(R.id.plan, plan.isEmpty() ? android.view.View.GONE : android.view.View.VISIBLE);
        String ps = Round.planStatus(ctx, r.course);
        String sub = ps.isEmpty() ? Round.NAMES[r.course] : ps;
        if (r.anyPlayed()) {
            sub = r.total() + " (" + Round.toPar(r.total() - r.parPlayed()) + ") thru " + r.playedCount();
        }
        if (r.played[i] || r.scoreSet(i) || r.puttsSet(i)) sub = (r.gir(i) ? "GIR ✓ · " : "No GIR · ") + sub;
        v.setTextViewText(R.id.total, sub);

        v.setTextViewText(R.id.score, String.valueOf(r.scoreOf(i)));
        v.setTextColor(R.id.score, r.scoreSet(i) ? WHITE : GREY);
        v.setTextViewText(R.id.putts, String.valueOf(r.puttsOf(i)));
        v.setTextColor(R.id.putts, r.puttsSet(i) ? WHITE : GREY);
        v.setTextViewText(R.id.drop, "DROP " + r.pen[i]);

        // On a par 3 the tee shot is the approach, so the GREEN row covers it.
        v.setViewVisibility(R.id.row_drive, par == 3 ? android.view.View.GONE : android.view.View.VISIBLE);
        drive(v, R.id.drive_l, r.drive[i] == Round.LEFT);
        drive(v, R.id.drive_f, r.drive[i] == Round.FAIRWAY);
        drive(v, R.id.drive_r, r.drive[i] == Round.RIGHT);
        drive(v, R.id.com_y, r.commit[i] == 1);
        drive(v, R.id.com_n, r.commit[i] == 0);
        int[] fids = {R.id.fp_tap, R.id.fp_10, R.id.fp_30, R.id.fp_long};
        for (int f = 0; f < fids.length; f++) {
            drive(v, fids[f], r.first[i] == f);
            v.setOnClickPendingIntent(fids[f], act(ctx, F_ + f, 40 + f));
        }
        int[] gids = {R.id.g_hit, R.id.g_short, R.id.g_long, R.id.g_left, R.id.g_right};
        for (int g = 0; g < gids.length; g++) {
            drive(v, gids[g], r.green[i] == g);
            v.setOnClickPendingIntent(gids[g], act(ctx, G_ + g, 30 + g));
        }

        v.setOnClickPendingIntent(R.id.prev, act(ctx, PREV, 1));
        v.setOnClickPendingIntent(R.id.next_top, act(ctx, SKIP, 2));
        v.setOnClickPendingIntent(R.id.score_up, act(ctx, S_UP, 3));
        v.setOnClickPendingIntent(R.id.score_dn, act(ctx, S_DN, 4));
        v.setOnClickPendingIntent(R.id.putts_up, act(ctx, P_UP, 5));
        v.setOnClickPendingIntent(R.id.putts_dn, act(ctx, P_DN, 6));
        v.setOnClickPendingIntent(R.id.drop, act(ctx, DROP, 7));
        v.setOnClickPendingIntent(R.id.com_y, act(ctx, C_Y, 13));
        v.setOnClickPendingIntent(R.id.com_n, act(ctx, C_N, 14));
        v.setOnClickPendingIntent(R.id.drive_l, act(ctx, D_L, 9));
        v.setOnClickPendingIntent(R.id.drive_f, act(ctx, D_F, 10));
        v.setOnClickPendingIntent(R.id.drive_r, act(ctx, D_R, 11));
        v.setOnClickPendingIntent(R.id.card, activity(ctx, MainActivity.class, 20));

        if (last) {
            v.setTextViewText(R.id.next, "SEND TO CADDY ✓");
            v.setOnClickPendingIntent(R.id.next, activity(ctx, SendActivity.class, 21));
        } else {
            v.setTextViewText(R.id.next, "NEXT HOLE ▶");
            v.setOnClickPendingIntent(R.id.next, act(ctx, NEXT, 12));
        }
        AppWidgetManager.getInstance(ctx).updateAppWidget(ids, v);
    }

    private static void drive(RemoteViews v, int id, boolean on) {
        v.setInt(id, "setBackgroundResource", on ? R.drawable.btn_on : R.drawable.btn);
        v.setTextColor(id, on ? INK : WHITE);
    }

    private static PendingIntent act(Context ctx, String action, int code) {
        Intent i = new Intent(ctx, GolfWidget.class).setAction(action);
        return PendingIntent.getBroadcast(ctx, code, i,
                PendingIntent.FLAG_UPDATE_CURRENT | PendingIntent.FLAG_IMMUTABLE);
    }

    private static PendingIntent activity(Context ctx, Class<?> c, int code) {
        Intent i = new Intent(ctx, c).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK);
        return PendingIntent.getActivity(ctx, code, i,
                PendingIntent.FLAG_UPDATE_CURRENT | PendingIntent.FLAG_IMMUTABLE);
    }
}
