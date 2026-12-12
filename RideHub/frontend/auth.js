// ==========================================
// RIDEHUB - AUTHENTICATION
// Connected with Java Backend
// ==========================================

const API_URL = "http://localhost:8080/api";

const loginForm = document.getElementById("loginForm");
const registerForm = document.getElementById("registerForm");

const showRegister = document.getElementById("showRegister");
const showLogin = document.getElementById("showLogin");

const roleButtons = document.querySelectorAll(".role-btn");

const phoneGroup = document.getElementById("phoneGroup");
const phoneInput = document.getElementById("phone");

const loginSwitch = showRegister.closest(".auth-switch");

const usernameInput = document.getElementById("username");
const passwordInput = document.getElementById("password");

const fullNameInput = document.getElementById("fullName");
const newUsernameInput = document.getElementById("newUsername");
const newPasswordInput = document.getElementById("newPassword");

let selectedRole = "PASSENGER";

function showMessage(message) {
    alert(message);
}

// ==========================================
// SWITCH TO REGISTRATION
// ==========================================

showRegister.addEventListener("click", function (event) {
    event.preventDefault();

    loginForm.classList.add("hidden");
    loginSwitch.classList.add("hidden");
    registerForm.classList.remove("hidden");
});

// ==========================================
// SWITCH TO LOGIN
// ==========================================

showLogin.addEventListener("click", function (event) {
    event.preventDefault();

    registerForm.classList.add("hidden");
    loginForm.classList.remove("hidden");
    loginSwitch.classList.remove("hidden");
});

// ==========================================
// SELECT ROLE
// ==========================================

roleButtons.forEach(function (button) {

    button.addEventListener("click", function () {

        selectedRole = button.dataset.role;

        roleButtons.forEach(function (btn) {
            btn.classList.remove("active");
        });

        button.classList.add("active");

        if (selectedRole === "DRIVER") {
            phoneGroup.classList.remove("hidden");
            phoneInput.required = true;
        } else {
            phoneGroup.classList.add("hidden");
            phoneInput.required = false;
            phoneInput.value = "";
        }
    });
});

// ==========================================
// LOGIN API
// ==========================================

loginForm.addEventListener("submit", async function (event) {

    event.preventDefault();

    const username = usernameInput.value.trim();
    const password = passwordInput.value;

    try {

        const response = await fetch(`${API_URL}/login`, {
            method: "POST",
            headers: {
                "Content-Type": "application/json"
            },
            body: JSON.stringify({
                username: username,
                password: password
            })
        });

        const result = await response.json();

        if (!response.ok) {
            showMessage(result.message || "Login failed.");
            return;
        }

        const user = result.user;

        sessionStorage.setItem(
            "ridehubUser",
            JSON.stringify(user)
        );

        showMessage(
            "Welcome " + user.name +
            "! You are logged in as " + user.role
        );

        if (user.role === "DRIVER") {
            window.location.href = "driver-dashboard.html";
        } else {
            window.location.href = "passenger-dashboard.html";
        }

    } catch (error) {

        console.error("Login error:", error);

        showMessage(
            "Cannot connect to RideHub server. Please check whether the backend is running."
        );
    }
});

// ==========================================
// REGISTRATION API
// ==========================================

registerForm.addEventListener("submit", async function (event) {

    event.preventDefault();

    const name = fullNameInput.value.trim();
    const username = newUsernameInput.value.trim();
    const password = newPasswordInput.value;
    const phone = phoneInput.value.trim();

    if (selectedRole === "DRIVER" && !phone) {
        showMessage("Please enter your phone number.");
        return;
    }

    const registrationData = {
        name: name,
        username: username,
        password: password,
        role: selectedRole,
        phone: phone
    };

    try {

        const response = await fetch(`${API_URL}/register`, {
            method: "POST",
            headers: {
                "Content-Type": "application/json"
            },
            body: JSON.stringify(registrationData)
        });

        const result = await response.json();

        if (!response.ok) {
            showMessage(result.message || "Registration failed.");
            return;
        }

        showMessage(
            result.message + "\nYou can now login to RideHub."
        );

        console.log("Registered user:", result.user);

        registerForm.reset();

        registerForm.classList.add("hidden");
        loginForm.classList.remove("hidden");
        loginSwitch.classList.remove("hidden");

        usernameInput.value = username;

    } catch (error) {

        console.error("Registration error:", error);

        showMessage(
            "Cannot connect to RideHub server. Please check whether the backend is running."
        );
    }
});

console.log("RideHub Authentication connected successfully!");