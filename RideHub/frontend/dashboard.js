const API_URL = "http://localhost:8080/api";

// Check logged-in driver
const user = JSON.parse(sessionStorage.getItem("ridehubUser"));

if (!user || user.role !== "DRIVER") {
    window.location.href = "auth.html";
}

// Display driver name
document.getElementById("driverName").textContent =
    `Welcome, ${user.name}!`;

// Set minimum date to today
const dateInput = document.getElementById("date");
const today = new Date().toISOString().split("T")[0];

dateInput.min = today;

// Logout
document.getElementById("logoutButton").addEventListener("click", () => {
    sessionStorage.removeItem("ridehubUser");
    window.location.href = "auth.html";
});

// Offer Ride Form
const offerRideForm = document.getElementById("offerRideForm");
const formMessage = document.getElementById("formMessage");
const publishButton = document.getElementById("publishButton");
const myRidesList = document.getElementById("myRidesList");

offerRideForm.addEventListener("submit", async (event) => {
    event.preventDefault();

    const rideData = {
        driverId: String(user.id),
        source: document.getElementById("source").value.trim(),
        destination: document.getElementById("destination").value.trim(),
        date: dateInput.value,
        departureTime: document.getElementById("departureTime").value,
        vehicle: document.getElementById("vehicle").value.trim(),
        seats: document.getElementById("seats").value,
        fare: document.getElementById("fare").value
    };

    formMessage.textContent = "Publishing your ride...";
    formMessage.className = "form-message";

    publishButton.disabled = true;
    publishButton.textContent = "Publishing...";

    try {
        const response = await fetch(`${API_URL}/rides`, {
            method: "POST",
            headers: {
                "Content-Type": "application/json"
            },
            body: JSON.stringify(rideData)
        });

        const result = await response.json();

        if (!response.ok || !result.success) {
            throw new Error(result.message || "Unable to publish ride.");
        }

        formMessage.textContent = "Ride published successfully!";
        formMessage.className = "form-message success";

        // Display newly published ride
        const rideCard = document.createElement("div");
        rideCard.className = "ride-card";

        const route = document.createElement("h3");
        route.textContent = `${result.ride.source} → ${result.ride.destination}`;

        const details = document.createElement("p");
        details.textContent =
            `Date: ${result.ride.date} | Time: ${result.ride.departureTime}`;

        const vehicle = document.createElement("p");
        vehicle.textContent = `Vehicle: ${result.ride.vehicle}`;

        const seats = document.createElement("p");
        seats.textContent =
            `Available Seats: ${result.ride.availableSeats}`;

        const fare = document.createElement("p");
        fare.textContent = `Fare per Seat: ₹${result.ride.farePerSeat}`;

        rideCard.append(route, details, vehicle, seats, fare);

        // Remove empty placeholder if present
        const emptyMessage = myRidesList.querySelector(".empty-message");
        if (emptyMessage) {
            emptyMessage.remove();
        }

        myRidesList.prepend(rideCard);

        offerRideForm.reset();
        dateInput.min = today;

    } catch (error) {
        formMessage.textContent = error.message;
        formMessage.className = "form-message error";

    } finally {
        publishButton.disabled = false;
        publishButton.textContent = "Publish Ride";
    }
});

// Load all rides published by the logged-in driver
async function loadMyRides() {

    myRidesList.textContent = "Loading your rides...";

    try {
        const response = await fetch(
            `${API_URL}/rides?driverId=${encodeURIComponent(user.id)}`
        );

        const result = await response.json();

        if (!response.ok || result.status !== "success") {
            throw new Error(result.message || "Failed to load rides.");
        }

        myRidesList.replaceChildren();

        if (!result.rides || result.rides.length === 0) {
            const emptyMessage = document.createElement("p");
            emptyMessage.className = "empty-message";
            emptyMessage.textContent = "You haven't published any rides yet.";
            myRidesList.appendChild(emptyMessage);
            return;
        }

        result.rides.forEach(ride => {

            const rideCard = document.createElement("div");
            rideCard.className = "ride-card";

            const heading = document.createElement("h3");
            heading.textContent = `${ride.source} → ${ride.destination}`;

            const details = [
                `Date: ${ride.date}`,
                `Time: ${ride.departureTime}`,
                `Vehicle: ${ride.vehicle}`,
                `Total Seats: ${ride.totalSeats}`,
                `Available Seats: ${ride.availableSeats}`,
                `Fare per Seat: ₹${ride.farePerSeat}`
            ];

            rideCard.appendChild(heading);

            details.forEach(detail => {
                const paragraph = document.createElement("p");
                paragraph.textContent = detail;
                rideCard.appendChild(paragraph);
            });

            myRidesList.appendChild(rideCard);
        });

    } catch (error) {
        myRidesList.textContent = error.message;
    }
}

// Load rides whenever the dashboard opens or refreshes
loadMyRides();