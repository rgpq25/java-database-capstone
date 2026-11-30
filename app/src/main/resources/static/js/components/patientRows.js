// patientRows.js
// Builds one row of the doctor dashboard table for an appointment.
// Clicking the patient ID opens the patient's record (previous appointments and prescriptions);
// clicking the prescription icon opens the form to write a prescription for this appointment.
export function createPatientRow(patient, appointmentId, doctorId, appointmentTime) {
  const tr = document.createElement("tr");

  const cell = (text, className) => {
    const td = document.createElement("td");
    td.textContent = text ?? "";
    if (className) td.className = className;
    return td;
  };

  const idCell = cell(patient.id, "patient-id");
  idCell.title = "View patient record";

  const time = appointmentTime ? String(appointmentTime).slice(11, 16) : "";

  const prescriptionCell = document.createElement("td");
  const icon = document.createElement("img");
  icon.src = "/assets/images/addPrescriptionIcon/addPrescription.png";
  icon.alt = "Add prescription";
  icon.title = "Add prescription";
  icon.className = "prescription-btn";
  icon.dataset.id = patient.id;
  prescriptionCell.appendChild(icon);

  tr.append(
    idCell,
    cell(patient.name),
    cell(time),
    cell(patient.phone),
    cell(patient.email),
    prescriptionCell
  );

  idCell.addEventListener("click", () => {
    window.location.href = `/pages/patientRecord.html?id=${patient.id}&doctorId=${doctorId}`;
  });

  icon.addEventListener("click", () => {
    window.location.href =
      `/pages/addPrescription.html?appointmentId=${appointmentId}&patientName=${encodeURIComponent(patient.name)}`;
  });

  return tr;
}
