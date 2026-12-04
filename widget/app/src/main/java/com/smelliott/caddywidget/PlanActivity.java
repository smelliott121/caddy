package com.smelliott.caddywidget;

import android.app.Activity;
import android.net.Uri;
import android.os.Bundle;
import android.widget.Toast;

import org.json.JSONObject;

/** Receives Caddy's plan (caddystats://plan?d={json}) and puts it on the widget. No screen of its own. */
public class PlanActivity extends Activity {
    @Override
    protected void onCreate(Bundle b) {
        super.onCreate(b);
        try {
            Uri u = getIntent().getData();
            String d = u == null ? null : u.getQueryParameter("d");
            JSONObject o = new JSONObject(d);
            String c = o.getString("c");
            int course = -1;
            for (int k = 0; k < Round.KEYS.length; k++) if (Round.KEYS[k].equals(c)) course = k;
            if (course < 0) throw new IllegalArgumentException();
            Round.savePlan(this, o.toString());
            Round r = Round.load(this);
            String tee = o.optString("tee", "");
            String msg;
            if (!r.anyPlayed()) {
                r = Round.fresh(course);
                r.tee = tee;
                Round.save(this, r);
                msg = "Plan loaded: new round at " + Round.NAMES[course] + (tee.isEmpty() ? "" : " (" + tee + " tees)");
            } else if (r.course == course) {
                r.tee = tee;
                Round.save(this, r);
                msg = "Plan updated for your round at " + Round.NAMES[course];
            } else {
                msg = "Plan saved. Start a new " + Round.NAMES[course] + " round from CARD to use it";
            }
            GolfWidget.draw(this);
            Toast.makeText(this, msg, Toast.LENGTH_LONG).show();
        } catch (Exception e) {
            Toast.makeText(this, "Couldn't read the plan from Caddy", Toast.LENGTH_LONG).show();
        }
        finish();
    }
}
