// adminDashboard.js
// Admin dashboard: loads all doctors, filters them by name/time/specialty,
// and adds new doctors through the "Add Doctor" modal.
import { openModal } from "./components/modals.js";
import { getDoctors, filterDoctors, saveDoctor } from "./services/doctorServices.js";
import { createDoctorCard } from "./components/doctorCard.js";

const contentDiv = document.getElementById("content");

// "Add Doctor" button is rendered by header.js (which runs before this module).
document.getElementById("addDocBtn")?.addEventListener("click", () => openModal("addDoctor"));

document.addEventListener("DOMContentLoaded", () => {
  loadDoctorCards();
});

// Re-filter whenever the search text or a dropdown changes.
document.getElementById("searchBar").addEventListener("input", filterDoctorsOnChange);
document.getElementById("filterTime").addEventListener("change", filterDoctorsOnChange);
document.getElementById("filterSpecialty").addEventListener("change", filterDoctorsOnChange);

async function loadDoctorCards() {
  try {
    const doctors = await getDoctors();
    renderDoctorCards(doctors);
  } catch (error) {
    console.error("Failed to load doctors:", error);
  }
}

async function filterDoctorsOnChange() {
  const name = document.getElementById("searchBar").value.trim() || null;
  const time = document.getElementById("filterTime").value || null;
  const specialty = document.getElementById("filterSpecialty").value || null;

  try {
    const { doctors } = await filterDoctors(name, time, specialty);
    renderDoctorCards(doctors);
  } catch (error) {
    console.error("Failed to filter doctors:", error);
    alert("❌ An error occurred while filtering doctors.");
  }
}

function renderDoctorCards(doctors) {
  contentDiv.innerHTML = "";
  if (!doctors || doctors.length === 0) {
    contentDiv.innerHTML = "<p class='no-results'>No doctors found with the given filters.</p>";
    return;
  }
  doctors.forEach((doctor) => contentDiv.appendChild(createDoctorCard(doctor)));
}

// Called by the "Save" button in the Add Doctor modal (wired in modals.js).
window.adminAddDoctor = async function () {
  const name = document.getElementById("doctorName").value.trim();
  const specialty = document.getElementById("specialization").value;
  const email = document.getElementById("doctorEmail").value.trim();
  const password = document.getElementById("doctorPassword").value;
  const phone = document.getElementById("doctorPhone").value.trim();
  const availableTimes = Array.from(
    document.querySelectorAll('input[name="availability"]:checked')
  ).map((checkbox) => checkbox.value);

  // Same rules as the Doctor model's validations, checked here for quick feedback.
  const problems = [];
  if (name.length < 3) problems.push("Name must be at least 3 characters.");
  if (!specialty) problems.push("Choose a specialization.");
  if (!/^\S+@\S+\.\S+$/.test(email)) problems.push("Enter a valid email.");
  if (password.length < 6) problems.push("Password must be at least 6 characters.");
  if (!/^[0-9]{10}$/.test(phone)) problems.push("Phone must be exactly 10 digits.");
  if (availableTimes.length === 0) problems.push("Select at least one available time.");
  if (problems.length > 0) {
    alert(problems.join("\n"));
    return;
  }

  const token = localStorage.getItem("token");
  if (!token) {
    alert("Session expired. Please log in again.");
    window.location.href = "/";
    return;
  }

  const doctor = { name, specialty, email, password, phone, availableTimes };
  const { success, message } = await saveDoctor(doctor, token);

  if (success) {
    alert(message);
    document.getElementById("modal").style.display = "none";
    window.location.reload();
  } else {
    alert("❌ " + message);
  }
};
