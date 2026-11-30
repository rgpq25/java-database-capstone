// doctorDashboard.js
// Doctor dashboard: lists the logged-in doctor's appointments for one day,
// filtered by an optional patient name. Defaults to today.
import { getAllAppointments } from "./services/appointmentRecordService.js";
import { createPatientRow } from "./components/patientRows.js";

const tableBody = document.getElementById("patientTableBody");
const datePicker = document.getElementById("datePicker");
const token = localStorage.getItem("token");

// Today's date as YYYY-MM-DD in the user's local time zone
// (toISOString() would use UTC and can be off by one day in the evening).
function todayLocal() {
  const now = new Date();
  const pad = (n) => String(n).padStart(2, "0");
  return `${now.getFullYear()}-${pad(now.getMonth() + 1)}-${pad(now.getDate())}`;
}

let selectedDate = todayLocal();
let patientName = "null"; // the backend expects the string "null" for "no name filter"

datePicker.value = selectedDate;

document.getElementById("searchBar").addEventListener("input", (e) => {
  const value = e.target.value.trim();
  patientName = value.length > 0 ? value : "null";
  loadAppointments();
});

document.getElementById("todayButton").addEventListener("click", () => {
  selectedDate = todayLocal();
  datePicker.value = selectedDate;
  loadAppointments();
});

datePicker.addEventListener("change", (e) => {
  selectedDate = e.target.value || todayLocal();
  loadAppointments();
});

function messageRow(text) {
  tableBody.innerHTML = "";
  const tr = document.createElement("tr");
  const td = document.createElement("td");
  td.colSpan = 6;
  td.className = "noPatientRecord";
  td.textContent = text;
  tr.appendChild(td);
  tableBody.appendChild(tr);
}

async function loadAppointments() {
  try {
    const data = await getAllAppointments(selectedDate, encodeURIComponent(patientName), token);
    const appointments = data.appointments ?? [];

    if (appointments.length === 0) {
      const day = selectedDate === todayLocal() ? "today" : selectedDate;
      messageRow(`No Appointments found for ${day}.`);
      return;
    }

    tableBody.innerHTML = "";
    appointments
      .slice()
      .sort((a, b) => String(a.appointmentTime).localeCompare(String(b.appointmentTime)))
      .forEach((appointment) => {
        const patient = {
          id: appointment.patientId,
          name: appointment.patientName,
          phone: appointment.patientPhone,
          email: appointment.patientEmail,
        };
        tableBody.appendChild(
          createPatientRow(patient, appointment.id, appointment.doctorId, appointment.appointmentTime)
        );
      });
  } catch (error) {
    console.error("Error loading appointments:", error);
    messageRow("Error loading appointments. Try again later.");
  }
}

document.addEventListener("DOMContentLoaded", () => {
  renderContent(); // render.js: sends users without a role back to role selection
  loadAppointments();
});
