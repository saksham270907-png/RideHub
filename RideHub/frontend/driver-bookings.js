
const driverUser = JSON.parse(
    sessionStorage.getItem("ridehubUser")
);

const bookingsContainer = document.getElementById("driverBookingsList");

// Check driver login
if (!driverUser || driverUser.role !== "DRIVER") {
    window.location.href = "auth.html";
}

// Escape HTML to prevent unsafe content
function escapeHTML(value) {
    return String(value ?? "").replace(/[&<>"']/g, char => ({
        "&": "&amp;",
        "<": "&lt;",
        ">": "&gt;",
        '"': "&quot;",
        "'": "&#039;"
    })[char]);
}

// Load driver's booking requests
async function loadDriverBookings() {

    bookingsContainer.innerHTML = "<p>Loading booking requests...</p>";

    try {
        const response = await fetch(
            `${API_URL}/driver/bookings?driverId=${encodeURIComponent(driverUser.id)}`
        );

        const result = await response.json();

        if (!response.ok) {
            throw new Error(result.message || "Unable to load bookings.");
        }

        const bookings = Array.isArray(result)
            ? result
            : (result.bookings || []);

        if (bookings.length === 0) {
            bookingsContainer.innerHTML =
                "<p>No booking requests available yet.</p>";
            return;
        }

        bookingsContainer.innerHTML = bookings.map(booking => {

            const status = String(booking.status || "PENDING").toUpperCase();

            return `
                <div class="booking-request-card">

                    <h3>${escapeHTML(booking.passengerName)}</h3>

                    <p>
                        <strong>Route:</strong>
                        ${escapeHTML(booking.source)}
                        → ${escapeHTML(booking.destination)}
                    </p>

                    <p>
                        <strong>Date:</strong>
                        ${escapeHTML(booking.date)}
                    </p>

                    <p>
                        <strong>Departure:</strong>
                        ${escapeHTML(booking.departureTime)}
                    </p>

                    <p>
                        <strong>Vehicle:</strong>
                        ${escapeHTML(booking.vehicle)}
                    </p>

                    <p>
                        <strong>Fare:</strong>
                        ₹${escapeHTML(booking.farePerSeat)}
                    </p>

                    <p class="booking-status">
                        <strong>Status:</strong> ${escapeHTML(status)}
                    </p>

                    ${
                        status === "PENDING"
                        ? `
                            <div class="booking-actions">
                                <button
                                    class="accept-booking-btn"
                                    onclick="decideBooking(${Number(booking.id)}, 'ACCEPT')">
                                    Accept
                                </button>

                                <button
                                    class="reject-booking-btn"
                                    onclick="decideBooking(${Number(booking.id)}, 'REJECT')">
                                    Reject
                                </button>
                            </div>
                        `
                        : ""
                    }

                </div>
            `;
        }).join("");

    } catch (error) {
        bookingsContainer.innerHTML =
            `<p>${escapeHTML(error.message)}</p>`;
    }
}

// Accept or reject a booking
async function decideBooking(bookingId, decision) {

    const confirmed = confirm(
        `Are you sure you want to ${decision.toLowerCase()} this booking?`
    );

    if (!confirmed) return;

    try {
        const response = await fetch(
            `${API_URL}/driver/booking-decision`,
            {
                method: "POST",
                headers: {
                    "Content-Type": "application/json"
                },
                body: JSON.stringify({
                    driverId: String(driverUser.id),
                    bookingId: String(bookingId),
                    decision: decision
                })
            }
        );

        const result = await response.json();

        if (!response.ok) {
            throw new Error(result.message || "Booking update failed.");
        }

        alert(`Booking ${decision.toLowerCase()}ed successfully!`);

        // Refresh booking requests
        loadDriverBookings();

        // Refresh My Rides to show updated available seats
        if (typeof loadMyRides === "function") {
            loadMyRides();
        }

    } catch (error) {
        alert(error.message);
    }
}

// Initial load
loadDriverBookings();