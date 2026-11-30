// header.js
// Renders the header into <div id="header"> based on the current role and login state.
// Loaded as a classic (non-module) script, so its functions are global and can be used in onclick.

const LOGO_HTML = `
  <div class="logo-section">
    <img src="/assets/images/logo/logo.png" alt="Hospital CMS Logo" class="logo-img">
    <span class="logo-title">Hospital CMS</span>
  </div>`;

function renderHeader() {
  const headerDiv = document.getElementById("header");
  if (!headerDiv) return;

  // Role selection page: start fresh, no navigation.
  const path = window.location.pathname;
  if (path === "/" || path.endsWith("/index.html")) {
    localStorage.removeItem("userRole");
    headerDiv.innerHTML = `<header class="header">${LOGO_HTML}</header>`;
    return;
  }

  const role = localStorage.getItem("userRole");
  const token = localStorage.getItem("token");

  // Roles that need a login must have a token; otherwise the session is over.
  if ((role === "loggedPatient" || role === "admin" || role === "doctor") && !token) {
    localStorage.removeItem("userRole");
    alert("Session expired or invalid login. Please log in again.");
    window.location.href = "/";
    return;
  }

  let headerContent = `<header class="header">${LOGO_HTML}<nav>`;

  if (role === "admin") {
    // The click handler is attached by adminDashboard.js, which owns the "Add Doctor" modal.
    headerContent += `
      <button id="addDocBtn" class="adminBtn">Add Doctor</button>
      <a href="#" id="logoutLink">Logout</a>`;
  } else if (role === "doctor") {
    headerContent += `
      <button class="adminBtn" onclick="selectRole('doctor')">Home</button>
      <a href="#" id="logoutLink">Logout</a>`;
  } else if (role === "patient") {
    // Click handlers are attached by patientDashboard.js, which owns the login/signup modals.
    headerContent += `
      <button id="patientLogin" class="adminBtn">Login</button>
      <button id="patientSignup" class="adminBtn">Sign Up</button>`;
  } else if (role === "loggedPatient") {
    headerContent += `
      <button id="home" class="adminBtn" onclick="window.location.href='/pages/loggedPatientDashboard.html'">Home</button>
      <button id="patientAppointments" class="adminBtn" onclick="window.location.href='/pages/patientAppointments.html'">Appointments</button>
      <a href="#" id="logoutPatientLink">Logout</a>`;
  }

  headerContent += `</nav></header>`;
  headerDiv.innerHTML = headerContent;

  attachHeaderButtonListeners();
}

// Wires the logout links rendered above.
function attachHeaderButtonListeners() {
  const logoutLink = document.getElementById("logoutLink");
  if (logoutLink) {
    logoutLink.addEventListener("click", (e) => {
      e.preventDefault();
      logout();
    });
  }

  const logoutPatientLink = document.getElementById("logoutPatientLink");
  if (logoutPatientLink) {
    logoutPatientLink.addEventListener("click", (e) => {
      e.preventDefault();
      logoutPatient();
    });
  }
}

// Admin/doctor logout: clear the session and go back to role selection.
function logout() {
  localStorage.removeItem("token");
  localStorage.removeItem("userRole");
  window.location.href = "/";
}

// Patient logout: drop the token but stay a (not logged-in) patient on the public doctor list.
function logoutPatient() {
  localStorage.removeItem("token");
  localStorage.setItem("userRole", "patient");
  window.location.href = "/pages/patientDashboard.html";
}

renderHeader();
