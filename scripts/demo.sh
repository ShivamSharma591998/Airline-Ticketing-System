#!/usr/bin/env bash
# End-to-end demo against a running instance (default http://localhost:8080).
# Usage:  ./scripts/demo.sh [base_url]
# Requires: curl, jq
set -euo pipefail

BASE_URL="${1:-http://localhost:8080}"
DATE="$(date -u -d '+7 days' +%Y-%m-%d 2>/dev/null || date -u -v+7d +%Y-%m-%d)"

section() { printf '\n=== %s ===\n' "$1"; }

section "1. Discover schedule XY201 (DXB -> JFK, daily)"
SCHEDULE_ID="$(curl -s "$BASE_URL/api/admin/schedules" | jq '.[] | select(.flightNumber=="XY201") | .scheduleId')"
echo "scheduleId = $SCHEDULE_ID ; flightDate = $DATE"

section "2. Search DXB -> JFK on $DATE"
curl -s "$BASE_URL/api/flights/search?source=DXB&destination=JFK&date=$DATE" \
  | jq -r '.[] | "\(.flightNumber)  dep \(.departureTime)  arr \(.arrivalTime)  avail \(.availableSeats)"'

section "3. Book seats 1A and 1B"
BOOKING="$(curl -s -X POST "$BASE_URL/api/bookings" -H 'Content-Type: application/json' -d "{
  \"scheduleId\": $SCHEDULE_ID,
  \"flightDate\": \"$DATE\",
  \"passengers\": [ {\"name\":\"Alice Traveler\",\"seat\":\"1A\"}, {\"name\":\"Bob Traveler\",\"seat\":\"1B\"} ]
}")"
PNR="$(echo "$BOOKING" | jq -r '.pnr')"
echo "PNR = $PNR ; status = $(echo "$BOOKING" | jq -r '.status') ; seats = $(echo "$BOOKING" | jq -c '.seats | map(.seat)')"

section "4. Seat map — availability"
curl -s "$BASE_URL/api/flights/$SCHEDULE_ID/seatmap?date=$DATE" \
  | jq -r '"availableSeats = \(.availableSeats) / \(.totalSeats)"'

section "5. Try to double-book seat 1A (expect HTTP 409)"
CODE="$(curl -s -o /dev/null -w '%{http_code}' -X POST "$BASE_URL/api/bookings" -H 'Content-Type: application/json' -d "{
  \"scheduleId\": $SCHEDULE_ID, \"flightDate\": \"$DATE\", \"passengers\": [ {\"name\":\"Mallory\",\"seat\":\"1A\"} ] }")"
echo "HTTP status = $CODE (409 = correctly rejected)"

section "6. Cancel booking $PNR"
curl -s -X POST "$BASE_URL/api/bookings/$PNR/cancel" | jq -r '"status = \(.status)"'

section "7. Seat map after cancel — availability restored"
curl -s "$BASE_URL/api/flights/$SCHEDULE_ID/seatmap?date=$DATE" \
  | jq -r '"availableSeats = \(.availableSeats) / \(.totalSeats)"'

printf '\nDemo complete.\n'
