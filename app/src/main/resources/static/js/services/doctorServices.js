// doctorServices.js
// All doctor-related API calls live here, so the pages never build URLs or parse responses themselves.
import { API_BASE_URL } from "../config/config.js";

const DOCTOR_API = API_BASE_URL + "/doctor";

// Reads a JSON body without crashing when the server sends an empty or non-JSON response.
async function readJson(response) {
  try {
    return await response.json();
  } catch {
    return {};
  }
}

/**
 * Fetch every doctor.
 * GET /doctor  →  { doctors: [...] }
 * Returns an array (empty on any error).
 */
export async function getDoctors() {
  try {
    const response = await fetch(DOCTOR_API);
    if (!response.ok) {
      throw new Error(`Server responded with ${response.status}`);
    }
    const data = await readJson(response);
    return data.doctors ?? [];
  } catch (error) {
    console.error("Error :: getDoctors ::", error);
    return [];
  }
}

/**
 * Delete a doctor (admin only).
 * DELETE /doctor/{id}/{token}
 * Returns { success, message }.
 */
export async function deleteDoctor(id, token) {
  try {
    const response = await fetch(`${DOCTOR_API}/${id}/${token}`, { method: "DELETE" });
    const data = await readJson(response);
    return {
      success: response.ok,
      message: data.message || (response.ok ? "Doctor deleted." : "Failed to delete doctor."),
    };
  } catch (error) {
    console.error("Error :: deleteDoctor ::", error);
    return { success: false, message: "Network error. Please try again later." };
  }
}

/**
 * Create a new doctor (admin only).
 * POST /doctor/{token} with the doctor as JSON.
 * Returns { success, message }.
 */
export async function saveDoctor(doctor, token) {
  try {
    const response = await fetch(`${DOCTOR_API}/${token}`, {
      method: "POST",
      headers: { "Content-Type": "application/json" },
      body: JSON.stringify(doctor),
    });
    const data = await readJson(response);
    return {
      success: response.ok,
      message: data.message || (response.ok ? "Doctor added." : "Failed to add doctor."),
    };
  } catch (error) {
    console.error("Error :: saveDoctor ::", error);
    return { success: false, message: "Network error. Please try again later." };
  }
}

/**
 * Filter doctors by name, time of day (AM/PM) and specialty.
 * GET /doctor/filter/{name}/{time}/{specialty}  →  { doctors: [...] }
 * Any filter left empty is sent as the string "null", which the backend treats as "no filter".
 * Returns { doctors: [...] } (empty list on any error).
 */
export async function filterDoctors(name, time, specialty) {
  const part = (value) => encodeURIComponent(value ?? "null");
  try {
    const response = await fetch(
      `${DOCTOR_API}/filter/${part(name)}/${part(time)}/${part(specialty)}`,
      { method: "GET", headers: { "Content-Type": "application/json" } }
    );
    if (!response.ok) {
      console.error("Error :: filterDoctors ::", response.status, response.statusText);
      return { doctors: [] };
    }
    const data = await readJson(response);
    return { doctors: data.doctors ?? [] };
  } catch (error) {
    console.error("Error :: filterDoctors ::", error);
    alert("❌ Something went wrong while filtering doctors.");
    return { doctors: [] };
  }
}
