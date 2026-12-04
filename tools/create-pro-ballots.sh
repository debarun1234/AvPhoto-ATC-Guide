#!/usr/bin/env bash
# Creates the Pro price ballot and the waitlist as GitHub issues. The website (docs/index.html)
# reads their thumbs-up counts live, so nothing else needs to be edited.
#
# Run once, from the repo, after `gh auth login`. Re-running creates duplicates, so run it once only.
# Issues must be created by the repo owner: the site ignores issues opened by anyone else.
set -euo pipefail

gh label create pro-vote --color FFD54A --description "Pro price ballot" 2>/dev/null || true
gh label create pro-waitlist --color 3FD8D4 --description "Pro waitlist" 2>/dev/null || true

vote_body="React with a 👍 on this issue to vote for this option. You can vote for more than one price. The count on the BLR Spotter website is read live from this issue. Pro is planned and not on sale."
wait_body="React with a 👍 on this issue to join the Pro waitlist. Reactions are public and tied to your GitHub account. Pro is planned and not on sale. Nothing is charged and no email is collected."

gh issue create --label pro-vote --title "Pro price: ₹49 a month" --body "$vote_body"
gh issue create --label pro-vote --title "Pro price: ₹99 a month" --body "$vote_body"
gh issue create --label pro-vote --title "Pro price: ₹149 a month" --body "$vote_body"
gh issue create --label pro-vote --title "Pro: I would stay on free" --body "$vote_body"
gh issue create --label pro-waitlist --title "Pro waitlist" --body "$wait_body"

echo "Done. Optionally pin the five issues from the GitHub web page."
