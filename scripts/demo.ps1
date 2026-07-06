<#
    End-to-end demo against a running instance (default http://localhost:8080).
    Usage:  pwsh ./scripts/demo.ps1   [-BaseUrl http://localhost:8080]
#>
param(
    [string]$BaseUrl = "http://localhost:8080"
)

$ErrorActionPreference = "Stop"

function Section($t) { Write-Host "`n=== $t ===" -ForegroundColor Cyan }

# Pick a near-future date (XY201 is a daily flight, so any in-window date works).
$date = (Get-Date).AddDays(7).ToString('yyyy-MM-dd')

Section "1. Discover schedule XY201 (DXB -> JFK, daily)"
$schedules = Invoke-RestMethod -Uri "$BaseUrl/api/admin/schedules"
$xy201 = $schedules | Where-Object { $_.flightNumber -eq 'XY201' }
$scheduleId = $xy201.scheduleId
"scheduleId = $scheduleId ; flightDate = $date"

Section "2. Search DXB -> JFK on $date"
Invoke-RestMethod -Uri "$BaseUrl/api/flights/search?source=DXB&destination=JFK&date=$date" |
    Format-Table flightNumber, departureTime, arrivalTime, availableSeats -AutoSize

Section "3. Book seats 1A and 1B"
$bookingBody = @{
    scheduleId = $scheduleId
    flightDate = $date
    passengers = @(
        @{ name = "Alice Traveler"; seat = "1A" },
        @{ name = "Bob Traveler";   seat = "1B" }
    )
} | ConvertTo-Json
$booking = Invoke-RestMethod -Method Post -Uri "$BaseUrl/api/bookings" -ContentType 'application/json' -Body $bookingBody
$pnr = $booking.pnr
"PNR = $pnr ; status = $($booking.status) ; seats = $($booking.seats.seat -join ', ')"

Section "4. Seat map (first two rows) - 1A/1B now BOOKED"
$seatMap = Invoke-RestMethod -Uri "$BaseUrl/api/flights/$scheduleId/seatmap?date=$date"
"availableSeats = $($seatMap.availableSeats) / $($seatMap.totalSeats)"
$seatMap.seats | Select-Object -First 12 | Format-Table seat, status -AutoSize

Section "5. Try to double-book seat 1A (expect 409 Conflict)"
try {
    $clash = @{ scheduleId = $scheduleId; flightDate = $date; passengers = @(@{ name = "Mallory"; seat = "1A" }) } | ConvertTo-Json
    Invoke-RestMethod -Method Post -Uri "$BaseUrl/api/bookings" -ContentType 'application/json' -Body $clash | Out-Null
    Write-Host "UNEXPECTED: double booking succeeded!" -ForegroundColor Red
} catch {
    Write-Host "Rejected as expected: $($_.Exception.Response.StatusCode) ($($_.ErrorDetails.Message))" -ForegroundColor Green
}

Section "6. Cancel booking $pnr (releases seats)"
$cancelled = Invoke-RestMethod -Method Post -Uri "$BaseUrl/api/bookings/$pnr/cancel"
"status = $($cancelled.status)"

Section "7. Seat map after cancel - availability restored"
$seatMap2 = Invoke-RestMethod -Uri "$BaseUrl/api/flights/$scheduleId/seatmap?date=$date"
"availableSeats = $($seatMap2.availableSeats) / $($seatMap2.totalSeats)"

Write-Host "`nDemo complete." -ForegroundColor Cyan
