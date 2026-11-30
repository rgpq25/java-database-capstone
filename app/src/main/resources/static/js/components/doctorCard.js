// doctorCard.js
// Builds one doctor card. The buttons depend on who is looking:
//   admin          → Delete
//   patient        → Book Now (asks them to log in first)
//   loggedPatient  → Book Now (opens the booking overlay)
import { deleteDoctor } from "../services/doctorServices.js";
import { getPatientData } from "../services/patientServices.js";

// Small helper: create an element with text content (textContent avoids HTML injection).
function textElement(tag, text, className) {
  const el = document.createElement(tag);
  el.textContent = text;
  if (className) el.className = className;
  return el;
}

export function createDoctorCard(doctor) {
  const card = document.createElement("div");
  card.classList.add("doctor-card");

  const role = localStorage.getItem("userRole");

  // --- Doctor information ---
  const infoDiv = document.createElement("div");
  infoDiv.classList.add("doctor-info");

  const times = doctor.availableTimes?.length ? doctor.availableTimes.join(", ") : "Not available";
  infoDiv.append(
    textElement("h3", doctor.name),
    textElement("p", `Specialization: ${doctor.specialty}`),
    textElement("p", `Email: ${doctor.email}`),
    textElement("p", `Available: ${times}`)
  );

  // --- Action buttons ---
  const actionsDiv = document.createElement("div");
  actionsDiv.classList.add("card-actions");

  if (role === "admin") {
    const removeBtn = textElement("button", "Delete");
    removeBtn.addEventListener("click", async () => {
      if (!confirm(`Delete ${doctor.name}? This also removes their appointments.`)) {
        return;
      }
      const token = localStorage.getItem("token");
      if (!token) {
        alert("Session expired. Please log in again.");
        window.location.href = "/";
        return;
      }
      const { success, message } = await deleteDoctor(doctor.id, token);
      alert(message);
      if (success) {
        card.remove();
      }
    });
    actionsDiv.appendChild(removeBtn);
  } else if (role === "patient") {
    const bookNow = textElement("button", "Book Now");
    bookNow.addEventListener("click", () => {
      alert("Patient needs to login first.");
    });
    actionsDiv.appendChild(bookNow);
  } else if (role === "loggedPatient") {
    const bookNow = textElement("button", "Book Now");
    bookNow.addEventListener("click", async (e) => {
      const token = localStorage.getItem("token");
      if (!token) {
        alert("Session expired. Please log in again.");
        window.location.href = "/pages/patientDashboard.html";
        return;
      }
      const patientData = await getPatientData(token);
      if (!patientData) {
        alert("❌ Could not load your patient details. Please log in again.");
        return;
      }
      // Loaded on demand: importing loggedPatient.js at the top would run its page code
      // (loading cards, wiring filters) on every page that shows doctor cards, like the admin dashboard.
      const { showBookingOverlay } = await import("../loggedPatient.js");
      showBookingOverlay(e, doctor, patientData);
    });
    actionsDiv.appendChild(bookNow);
  }

  card.append(infoDiv, actionsDiv);
  return card;
}
