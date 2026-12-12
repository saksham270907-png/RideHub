const API_URL = "http://localhost:8080/api";

// Check logged-in passenger
const user = JSON.parse(sessionStorage.getItem("ridehubUser"));

if (!user || user.role !== "PASSENGER") {
    window.location.href = "auth.html";
}

// Display passenger name
document.getElementById("passengerName").textContent = user.name;


// Logout
document.getElementById("logoutButton").addEventListener("click", function () {
    sessionStorage.removeItem("ridehubUser");
    window.location.href = "auth.html";
});


// Set minimum travel date to today
const dateInput = document.getElementById("date");

const today = new Date();
const localDate = new Date(
    today.getTime() - today.getTimezoneOffset() * 60000
).toISOString().split("T")[0];

dateInput.min = localDate;


// HTML safety helper
function escapeHTML(value) {
    return String(value ?? "").replace(/[&<>"']/g, function (character) {
        const entities = {
            "&": "&amp;",
            "<": "&lt;",
            ">": "&gt;",
            '"': "&quot;",
            "'": "&#039;"
        };

        return entities[character];
    });
}


// Search Rides
document.getElementById("searchRideForm").addEventListener("submit", async function (event) {

    event.preventDefault();

    const source = document.getElementById("source").value.trim();
    const destination = document.getElementById("destination").value.trim();
    const date = dateInput.value;

    const searchMessage = document.getElementById("searchMessage");
    const ridesList = document.getElementById("ridesList");
    const searchButton = document.getElementById("searchButton");

    if (source.toLowerCase() === destination.toLowerCase()) {
        searchMessage.textContent = "Source and destination cannot be the same.";
        return;
    }

    searchButton.disabled = true;
    searchMessage.textContent = "Searching for available rides...";
    ridesList.innerHTML = "";

    try {

        const params = new URLSearchParams({
            source: source,
            destination: destination,
            date: date
        });

        const response = await fetch(
            `${API_URL}/rides/search?${params.toString()}`
        );

        const result = await response.json();

        if (!response.ok || result.status !== "success") {
            throw new Error(result.message || "Unable to search rides.");
        }

        displayRides(result.rides || []);

        if (!result.rides || result.rides.length === 0) {
            searchMessage.textContent = "No rides found for this route and date.";
        } else {
            searchMessage.textContent =
                `${result.rides.length} ride(s) found successfully.`;
        }

    } catch (error) {

        searchMessage.textContent =
            "Unable to search rides. Please check whether the server is running.";

        console.error("Search error:", error);

    } finally {

        searchButton.disabled = false;

    }

});


// Display Available Rides
function displayRides(rides) {

    const ridesList = document.getElementById("ridesList");

    if (rides.length === 0) {
        ridesList.innerHTML =
            '<p class="empty-message">No available rides found.</p>';
        return;
    }

    ridesList.innerHTML = rides.map(ride => `

        <div class="ride-card">

            <h3>${escapeHTML(ride.source)} → ${escapeHTML(ride.destination)}</h3>

            <p><strong>Driver:</strong> ${escapeHTML(ride.driverName || "Driver")}</p>

            <p><strong>Date:</strong> ${escapeHTML(ride.date)}</p>

            <p><strong>Time:</strong> ${escapeHTML(ride.departureTime)}</p>

            <p><strong>Vehicle:</strong> ${escapeHTML(ride.vehicle)}</p>

            <p><strong>Available Seats:</strong> ${escapeHTML(ride.availableSeats)}</p>

            <p><strong>Fare per Seat:</strong> ₹${escapeHTML(ride.farePerSeat)}</p>

            <button
                class="book-ride-button"
                onclick="bookRide(${Number(ride.id)})">
                Book Ride
            </button>

        </div>

    `).join("");

}


// Book Ride
async function bookRide(rideId) {

    const confirmBooking = confirm(
        "Are you sure you want to request this ride?"
    );

    if (!confirmBooking) {
        return;
    }

    try {

        const response = await fetch(`${API_URL}/bookings`, {

            method: "POST",

            headers: {
                "Content-Type": "application/json"
            },

            body: JSON.stringify({
                passengerId: String(user.id),
                rideId: String(rideId)
            })

        });

        const result = await response.json();

        if (!response.ok || result.status !== "success") {
            throw new Error(result.message || "Booking request failed.");
        }

        alert("Ride booking request submitted successfully!");

        loadMyBookings();

        // Refresh search results to show updated seats
        document.getElementById("searchRideForm").requestSubmit();

    } catch (error) {

        alert(error.message);
        console.error("Booking error:", error);

    }

}


// Load My Bookings
async function loadMyBookings() {

    const bookingsList = document.getElementById("myBookingsList");

    try {

        const response = await fetch(
            `${API_URL}/bookings?passengerId=${encodeURIComponent(user.id)}`
        );

        const result = await response.json();

        if (!response.ok || result.status !== "success") {
            throw new Error(result.message || "Unable to load bookings.");
        }

        displayBookings(result.bookings || []);

    } catch (error) {

        bookingsList.innerHTML =
            '<p class="empty-message">Unable to load bookings right now.</p>';

        console.error("Bookings error:", error);

    }

}


// Display My Bookings
function displayBookings(bookings) {

    const bookingsList = document.getElementById("myBookingsList");

    if (bookings.length === 0) {
        bookingsList.innerHTML =
            '<p class="empty-message">You have not booked any rides yet.</p>';
        return;
    }

    bookingsList.innerHTML = bookings.map(booking => `

        <div class="booking-card">

            <h3>${escapeHTML(booking.source)} → ${escapeHTML(booking.destination)}</h3>

            <p><strong>Booking ID:</strong> ${escapeHTML(booking.id)}</p>

            <p><strong>Date:</strong> ${escapeHTML(booking.date)}</p>

            <p><strong>Time:</strong> ${escapeHTML(booking.departureTime)}</p>

            <p><strong>Fare per Seat:</strong> ₹${escapeHTML(booking.farePerSeat)}</p>

            <p><strong>Status:</strong> ${escapeHTML(booking.status)}</p>

        </div>

    `).join("");

}


// Load bookings when dashboard opens
loadMyBookings();