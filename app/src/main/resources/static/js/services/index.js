// index.js
// Role selection page: opens the admin/doctor login modals and handles their login requests.
// On success the JWT token is saved in localStorage and the user is sent to their dashboard.
import { openModal } from "../components/modals.js";
import { API_BASE_URL } from "../config/config.js";

const ADMIN_API = API_BASE_URL + "/admin";
const DOCTOR_API = API_BASE_URL + "/doctor/login";

window.onload = function () {
  const adminBtn = document.getElementById("adminLogin");
  const doctorBtn = document.getElementById("doctorLogin");

  if (adminBtn) {
    adminBtn.addEventListener("click", () => openModal("adminLogin"));
  }
  if (doctorBtn) {
    doctorBtn.addEventListener("click", () => openModal("doctorLogin"));
  }
};

// Sends the credentials and returns the token, or null when the login is rejected.
async function requestToken(url, credentials) {
  const response = await fetch(url, {
    method: "POST",
    headers: { "Content-Type": "application/json" },
    body: JSON.stringify(credentials),
  });
  if (!response.ok) {
    return null;
  }
  const data = await response.json();
  return data.token ?? null;
}

// Called by the "Login" button in the admin login modal (wired in modals.js).
window.adminLoginHandler = async function () {
  const username = document.getElementById("username").value.trim();
  const password = document.getElementById("password").value;

  if (!username || !password) {
    alert("Please enter your username and password.");
    return;
  }

  try {
    const token = await requestToken(ADMIN_API, { username, password });
    if (!token) {
      alert("❌ Invalid credentials!");
      return;
    }
    localStorage.setItem("token", token);
    selectRole("admin"); // render.js: redirects to /adminDashboard/{token}
  } catch (error) {
    console.error("Error :: adminLoginHandler ::", error);
    alert("❌ Something went wrong. Please try again later.");
  }
};

// Called by the "Login" button in the doctor login modal (wired in modals.js).
window.doctorLoginHandler = async function () {
  const email = document.getElementById("email").value.trim();
  const password = document.getElementById("password").value;

  if (!email || !password) {
    alert("Please enter your email and password.");
    return;
  }

  try {
    const token = await requestToken(DOCTOR_API, { email, password });
    if (!token) {
      alert("❌ Invalid credentials!");
      return;
    }
    localStorage.setItem("token", token);
    selectRole("doctor"); // render.js: redirects to /doctorDashboard/{token}
  } catch (error) {
    console.error("Error :: doctorLoginHandler ::", error);
    alert("❌ Something went wrong. Please try again later.");
  }
};
