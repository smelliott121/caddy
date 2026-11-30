# Caddy

A phone golf caddy for Jersey courses (Les Mielles, Wheatlands).

- Plays-like yardages from live weather (Open-Meteo), slope and ground, with a club and aim for every shot
- Course map: satellite imagery, greens, bunkers and water from OpenStreetMap, live GPS front/middle/back
- Expected-score aim: a Monte Carlo over your shot pattern that steers you away from water and sand
- Learn-as-you-play: logged shots adjust club distances and aim
- Shot tracking with strokes gained, finished rounds, and a WHS handicap index

Live app: https://smelliott121.github.io/caddy/ (the previous version is at `classic.html`).

## Caddy Stats widget (cover screen)
A small Android widget in `widget/` for tapping in each hole on the Flip cover screen: score, where the drive went, putts and drops (GIR is worked out).
On the last hole, **Send to Caddy** opens this app and saves the round with your fairways, greens and putts against Caddy's targets.

Install: open the **Releases** page, download `CaddyStats.apk` from the "widget" release, install it, then add **Caddy Stats (cover screen)** in Settings → Cover screen → Widgets.

## Credits
- Strokes-gained baselines, expected strokes, WHS handicap and geo helpers: [OGA, Open Golf App](https://github.com/cner-smith/opengolfapp), MIT licence, bundled unchanged in `oga-core.js` (see `LICENSE-OGA.txt`).
- Map approach (Overpass + Esri imagery) follows [Ace](https://github.com/bdlucas1/ace); no Ace code is included.
- Course data © OpenStreetMap contributors (ODbL). Imagery © Esri. Weather and elevation from Open-Meteo. Map rendering by Leaflet.
