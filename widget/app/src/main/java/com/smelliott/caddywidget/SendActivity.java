package com.smelliott.caddywidget;

import android.app.Activity;
import android.content.Intent;
import android.net.Uri;
import android.os.Bundle;
import android.widget.Toast;

/** Marks the last hole played, then opens Caddy with the round in the link. No screen of its own. */
public class SendActivity extends Activity {
    @Override
    protected void onCreate(Bundle b) {
        super.onCreate(b);
        Round r = Round.load(this);
        r.played[r.hole] = true;
        Round.save(this, r);
        GolfWidget.draw(this);
        send(this, r);
        finish();
    }

    static void send(Activity a, Round r) {
        if (!r.anyPlayed()) {
            Toast.makeText(a, "No holes played yet", Toast.LENGTH_SHORT).show();
            return;
        }
        try {
            a.startActivity(new Intent(Intent.ACTION_VIEW, Uri.parse(r.caddyLink())));
        } catch (Exception e) {
            Toast.makeText(a, "No browser to open Caddy", Toast.LENGTH_SHORT).show();
        }
    }
}
