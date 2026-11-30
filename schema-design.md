# Smart Clinic – Database Schema Design

The Smart Clinic Management System stores data in two databases:

- **MySQL** (database `cms`) holds the core, structured data: admins, doctors, patients and appointments. These records have fixed fields and depend on each other (an appointment always points to one doctor and one patient), so a relational schema with foreign keys keeps them consistent.
- **MongoDB** (database `prescriptions`) holds prescriptions. Their content varies from case to case (one or several medicines, optional notes, refill information), so a flexible document model fits better than a rigid table.

## MySQL Database Design

Table and column names follow the naming that Spring Data JPA / Hibernate generates from the Java models: the `Doctor` entity maps to the `doctor` table, and camelCase fields become snake_case columns. Using the same names here means this design matches the tables the application actually creates.

### Table: admin

| Column   | Data Type    | Constraints                  | Notes |
|----------|--------------|------------------------------|-------|
| id       | BIGINT       | PRIMARY KEY, AUTO_INCREMENT  | |
| username | VARCHAR(50)  | NOT NULL, UNIQUE             | Used to log into the admin dashboard |
| password | VARCHAR(255) | NOT NULL                     | Stored hashed, never returned in API responses |

### Table: doctor

| Column    | Data Type    | Constraints                  | Notes |
|-----------|--------------|------------------------------|-------|
| id        | BIGINT       | PRIMARY KEY, AUTO_INCREMENT  | |
| name      | VARCHAR(100) | NOT NULL                     | 3–100 characters (validated in the app) |
| specialty | VARCHAR(50)  | NOT NULL                     | e.g. Cardiologist, Dermatologist |
| email     | VARCHAR(100) | NOT NULL, UNIQUE             | Login identifier; format validated in the app |
| password  | VARCHAR(255) | NOT NULL                     | Minimum 6 characters before hashing |
| phone     | VARCHAR(20)  | NOT NULL                     | New input must be exactly 10 digits (validated in the app); the column is wider so formatted legacy numbers like `555-101-2020` still fit |

### Table: doctor_available_times

A doctor has several available time slots. Storing them in their own table, instead of a comma-separated column, keeps the schema normalized (first normal form). JPA creates this table from the `@ElementCollection` on `Doctor.availableTimes`.

| Column          | Data Type   | Constraints                                       | Notes |
|-----------------|-------------|---------------------------------------------------|-------|
| doctor_id       | BIGINT      | NOT NULL, FOREIGN KEY → doctor(id) ON DELETE CASCADE | Slots are removed together with the doctor |
| available_times | VARCHAR(20) | NOT NULL                                          | One slot per row, e.g. `09:00-10:00` |

### Table: patient

| Column   | Data Type    | Constraints                  | Notes |
|----------|--------------|------------------------------|-------|
| id       | BIGINT       | PRIMARY KEY, AUTO_INCREMENT  | |
| name     | VARCHAR(100) | NOT NULL                     | 3–100 characters |
| email    | VARCHAR(100) | NOT NULL, UNIQUE             | Login identifier; one account per email |
| password | VARCHAR(255) | NOT NULL                     | Minimum 6 characters before hashing |
| phone    | VARCHAR(20)  | NOT NULL                     | New input must be exactly 10 digits; wider column for formatted legacy numbers |
| address  | VARCHAR(255) | NOT NULL                     | Up to 255 characters |

### Table: appointment

| Column           | Data Type | Constraints                                  | Notes |
|------------------|-----------|----------------------------------------------|-------|
| id               | BIGINT    | PRIMARY KEY, AUTO_INCREMENT                  | |
| doctor_id        | BIGINT    | NOT NULL, FOREIGN KEY → doctor(id)           | Many appointments belong to one doctor |
| patient_id       | BIGINT    | NOT NULL, FOREIGN KEY → patient(id)          | Many appointments belong to one patient |
| appointment_time | DATETIME  | NOT NULL                                     | Start time; each appointment lasts 1 hour, so the end time is calculated, not stored |
| status           | INT       | NOT NULL, DEFAULT 0, CHECK (status IN (0, 1, 2)) | 0 = Scheduled, 1 = Completed (set when the doctor writes the prescription), 2 = reserved for Cancelled |

Additional constraint: `UNIQUE (doctor_id, appointment_time)` so a doctor can't be double-booked for the same slot.

### Relationships

- **doctor 1 → N appointment**: a doctor has many appointments; each appointment has exactly one doctor.
- **patient 1 → N appointment**: a patient has many appointments; each appointment has exactly one patient.
- **doctor 1 → N doctor_available_times**: a doctor has many available slots.
- **appointment 1 → 0..1 prescription** (across databases): the link is stored in MongoDB as `appointmentId`.

### Design decisions

- **Deleting doctors or patients:** appointments use the default `RESTRICT` behavior on their foreign keys. Appointment history is medical data that shouldn't disappear by accident through a cascade. Deleting a doctor or patient is a deliberate admin action, and in that case the application deletes their appointments explicitly first, in the same transaction.
- **Validation in two places:** rules like email format, 10-digit phones and name lengths are enforced in Java with Jakarta Validation (`@Email`, `@Pattern`, `@Size`), while the database enforces what must hold no matter what (NOT NULL, UNIQUE, foreign keys).
- **Passwords:** stored as hashes in `VARCHAR(255)`, and hidden from JSON responses with `@JsonProperty(access = WRITE_ONLY)`.
- **Overlapping appointments:** not allowed. The `UNIQUE (doctor_id, appointment_time)` constraint blocks two bookings for the same doctor and slot, and the service layer also checks that the time is one of the doctor's available slots.
- **Doctor availability:** each doctor has their own time slots in `doctor_available_times`, because working hours differ between doctors.
- **Appointment history:** completed appointments (and their prescriptions) are kept. Only a *scheduled* appointment can be cancelled, and cancelling deletes the row: keeping it with `status = 2` would leave the `UNIQUE (doctor_id, appointment_time)` slot taken, so nobody else could book that time. Status 2 stays reserved in case cancelled bookings need to be kept later (that would need the unique constraint to ignore cancelled rows).
- **Prescriptions and appointments:** a prescription is always tied to a specific appointment (`appointmentId` is required), because a doctor writes it during or after a visit.
- **Status as INT:** keeps the column compact and makes it easy to add more states later.

## MongoDB Collection Design

### Collection: prescriptions

Each document is one prescription written by a doctor at the end of an appointment. It references the MySQL appointment through `appointmentId` instead of copying the whole appointment.

```json
{
  "_id": "ObjectId('6807dd712725f013281e7201')",
  "patientName": "John Smith",
  "appointmentId": 51,
  "medication": "Paracetamol",
  "dosage": "500mg every 6 hours",
  "doctorNotes": "Take after meals. Return if the fever lasts more than 3 days.",
  "refillCount": 2,
  "pharmacy": {
    "name": "Walgreens SF",
    "location": "Market Street"
  },
  "medications": [
    { "name": "Paracetamol", "dosage": "500mg", "frequency": "every 6 hours", "durationDays": 5 },
    { "name": "Vitamin C",   "dosage": "1000mg", "frequency": "once a day",   "durationDays": 10 }
  ],
  "tags": ["fever", "follow-up"],
  "createdAt": "2025-05-22T10:15:00Z"
}
```

| Field         | Type     | Required | Notes |
|---------------|----------|----------|-------|
| _id           | ObjectId | Yes      | Generated by MongoDB |
| patientName   | String   | Yes      | 3–100 characters; copied for quick display without querying MySQL |
| appointmentId | Long     | Yes      | References `appointment.id` in MySQL |
| medication    | String   | Yes      | Main medication, 3–100 characters |
| dosage        | String   | Yes      | Dosage instructions |
| doctorNotes   | String   | No       | Up to 200 characters |
| refillCount   | Int      | No       | Optional refill information |
| pharmacy      | Object   | No       | Nested object with the preferred pharmacy |
| medications   | Array    | No       | Nested list for prescriptions with several medicines |
| tags          | Array    | No       | Free labels for search and filtering |
| createdAt     | Date     | No       | When the prescription was written |

### Design decisions

- **Why MongoDB for prescriptions:** prescriptions don't all have the same shape. Some have one medicine, others several, some include pharmacy or refill details. A document can grow with these optional fields without schema migrations.
- **Reference, not embed, the appointment:** the appointment, doctor and patient already live in MySQL. Storing only `appointmentId` avoids duplicated data getting out of sync. `patientName` is the one deliberate copy, so the prescription view can show the name without a cross-database lookup.
- **Required fields match the Java model:** `patientName`, `appointmentId`, `medication` and `dosage` are required by the `Prescription` document class; the nested and array fields are optional extensions that MongoDB allows without changing existing documents.
- **Schema evolution:** new fields can be added to new documents without migrating old ones. The application treats optional fields as possibly missing, so older prescriptions keep working.

### Possible future collection: messages

Chat between a patient and a doctor is another good fit for MongoDB: each message is self-contained, attachments are optional, and the volume can grow quickly. It references users by ID only.

```json
{
  "_id": "ObjectId('6807e01a2725f013281e7300')",
  "appointmentId": 51,
  "sender": { "role": "patient", "id": 26 },
  "receiver": { "role": "doctor", "id": 3 },
  "text": "Should I keep taking the tablets after the fever goes down?",
  "attachments": [
    { "fileName": "temperature-log.pdf", "url": "/files/6807e01a/temperature-log.pdf" }
  ],
  "read": false,
  "sentAt": "2025-05-23T08:42:00Z"
}
```
