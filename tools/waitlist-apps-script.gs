/**
 * BLR Spotter: Pro waitlist backend (Google Apps Script web app).
 *
 * Setup, about five minutes, in the Google account that should own the emails:
 *  1. Create a new Google Sheet. Name it "BLR Spotter Pro waitlist". Copy its ID from the address bar
 *     (the long text between /d/ and /edit).
 *  2. Go to script.google.com > New project. Delete the sample code and paste this whole file.
 *     Set SHEET_ID below to the ID from step 1. Save.
 *  3. Deploy > New deployment > type "Web app".
 *       Execute as: Me
 *       Who has access: Anyone
 *     Click Deploy and allow the permissions it asks for.
 *  4. Copy the Web app URL (it ends in /exec).
 *  5. Put that URL in docs/config.js as BLR_WAITLIST_URL, commit and push.
 *
 * After you change this script, use Deploy > Manage deployments > edit > New version, or the page keeps running the old code.
 *
 * What it does
 *  - GET  returns {"count": N}, the number of people on the waitlist. Only the count is public.
 *  - POST adds {email, price, consent, website}. A repeat email is not counted twice.
 *  - The Sheet is private to your account. Emails are never returned by this script.
 *  - "website" is a hidden honeypot field. Bots fill it; people do not. Those posts are ignored.
 *
 * The count is the number of rows under the header. Anyone can post fake emails to a public form, so
 * open the Sheet now and then and delete spam rows; the count follows the Sheet.
 * To delete someone who asks, delete their row.
 */

var SHEET_ID = "PASTE_YOUR_SHEET_ID_HERE";
var SHEET_NAME = "Waitlist";
var PRICES = ["49", "99", "149", "free", ""];

function sheet_() {
  var ss = SpreadsheetApp.openById(SHEET_ID);
  var sh = ss.getSheetByName(SHEET_NAME);
  if (!sh) {
    sh = ss.insertSheet(SHEET_NAME);
    sh.appendRow(["Joined", "Email", "Price per month"]);
    sh.setFrozenRows(1);
  }
  return sh;
}

function count_() {
  return Math.max(sheet_().getLastRow() - 1, 0);
}

function json_(obj) {
  return ContentService.createTextOutput(JSON.stringify(obj)).setMimeType(ContentService.MimeType.JSON);
}

function doGet() {
  return json_({ count: count_() });
}

function doPost(e) {
  var lock = LockService.getScriptLock();
  lock.waitLock(15000);
  try {
    var p = {};
    try { p = JSON.parse(e.postData.contents); } catch (err) { return json_({ ok: false, error: "bad_request" }); }

    if (p.website) return json_({ ok: true, count: count_() }); // honeypot: pretend it worked

    var email = String(p.email || "").trim().toLowerCase();
    // A leading = + - @ would be read as a formula by Sheets, so those are refused.
    if (email.length > 254 || !/^[a-z0-9][^\s@]*@[^\s@]+\.[^\s@]{2,}$/.test(email)) return json_({ ok: false, error: "invalid_email" });
    if (p.consent !== true) return json_({ ok: false, error: "consent_required" });

    var price = String(p.price || "");
    if (PRICES.indexOf(price) < 0) price = "";

    var sh = sheet_();
    var last = sh.getLastRow();
    if (last > 1) {
      var emails = sh.getRange(2, 2, last - 1, 1).getValues();
      for (var i = 0; i < emails.length; i++) {
        if (String(emails[i][0]).toLowerCase() === email) return json_({ ok: true, already: true, count: count_() });
      }
    }
    sh.appendRow([new Date(), email, price]);
    return json_({ ok: true, count: count_() });
  } finally {
    lock.releaseLock();
  }
}
