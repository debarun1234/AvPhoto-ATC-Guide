# Emails to the data providers (send before the Play release)

Send from your project contact address (the one in the app's Contact card). Not sent yet. Edit freely.

## adsb.lol (asks production users to tell them)
Their API page says: if you use the API in production, let them know so a change does not break your app.
Contact: through https://adsb.lol (Discord, or GitHub issues on github.com/adsblol/api).

Subject: BLR Spotter, a free Android app using api.adsb.lol

Hello,

I am releasing a free Android app called BLR Spotter on Google Play. It helps plane photographers choose where to stand at Bengaluru airport. It shows aircraft near the airport using your /v2/point endpoint, with adsb.fi as a fallback. No ads, no accounts, no analytics.

It sends a User-Agent of BLRSpotter/0.1 (Android; +https://github.com/debarun1234/AvPhoto-ATC-Guide) and polls about every 10 to 15 seconds only while the map is open. adsb.lol is credited in the app (About > Data sources).

Please tell me if you would like me to change anything (rate, attribution, an API key). Thank you for running the service.

Debarun Ghosh

## OpenSky Network (non-commercial research and education)
Their terms limit the free API to non-profit research, education and similar. A free hobby app is a grey area, so ask.
Contact: contact@opensky-network.org

Subject: Free hobby app using the OpenSky REST API, permission question

Hello,

I am releasing a free Android app, BLR Spotter, for plane photographers at Bengaluru airport. It uses the anonymous OpenSky REST API (/states/all for a bounding box, and /tracks/all for a single aircraft trail) at a low rate, within the 400 daily credits. It has no ads, no accounts and no payments, and OpenSky is credited in the app.

Your documentation says the API is for research and non-commercial use. Is a free app like this acceptable under your terms? If not, I will remove OpenSky from the app. I may later offer a paid version of the app; I would not use OpenSky data for that without a commercial agreement.

Thank you,
Debarun Ghosh

## adsb.fi (personal, non-commercial; commercial users should contact them)
Contact: via https://adsb.fi (Discord, or the GitHub repo adsbfi/opendata).

Subject: BLR Spotter, free app using opendata.adsb.fi as a fallback

Hello,

My free Android app BLR Spotter uses opendata.adsb.fi/api/v2 (lat/lon/dist) only as a fallback when adsb.lol is unavailable, at well under 1 request per second, with no ads or accounts. adsb.fi is credited in the app. Your terms say personal, non-commercial use; is a free app on Google Play acceptable? Happy to remove it if not.

Thank you,
Debarun Ghosh

## No email needed
- Open-Meteo: the free API is for non-commercial use under 10,000 calls a day; data is CC BY 4.0, so attribution is needed (already in About). A paid Pro would count as commercial and then needs their paid plan.
- OpenStreetMap tiles: allowed for distributed apps with a distinct User-Agent, attribution on the map (the copyright overlay is on), and no offline or bulk tile download. Do not add "download tiles for offline use".
- Overpass, adsbdb, aviationweather.gov: fair use; keep requests low.
