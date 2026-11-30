# User Stories – Smart Clinic Management System

## Admin User Stories

1. **Admin login**
   As an admin, I want to log into the portal with my username and password, so that I can manage the platform securely.
   - Acceptance criteria: Valid credentials open the admin dashboard; invalid credentials show an error message.
   - Priority: High | Story points: 2

2. **Admin logout**
   As an admin, I want to log out of the portal, so that system access stays protected.
   - Acceptance criteria: The session/token is cleared and the user is redirected to the login page.
   - Priority: High | Story points: 1

3. **Add doctors**
   As an admin, I want to add doctors to the portal, so that patients can find and book appointments with them.
   - Acceptance criteria: The form requires name, specialty, email, phone and available times; the new doctor appears in the doctor list.
   - Priority: High | Story points: 3

4. **Delete doctors**
   As an admin, I want to delete a doctor's profile from the portal, so that the list of active doctors stays up to date.
   - Acceptance criteria: A confirmation is required before deleting; the doctor is removed from the list.
   - Priority: Medium | Story points: 2

5. **Appointment statistics**
   As an admin, I want to run a stored procedure in the MySQL CLI to get the number of appointments per month, so that I can track usage statistics.
   - Acceptance criteria: The procedure returns the appointment count grouped by month.
   - Priority: Medium | Story points: 3

## Patient User Stories

1. **Browse doctors without logging in**
   As a patient, I want to view a list of doctors without logging in, so that I can explore options before registering.
   - Acceptance criteria: The doctor list shows name and specialty and can be searched/filtered by name or specialty.
   - Priority: High | Story points: 2

2. **Sign up**
   As a patient, I want to sign up using my email and password, so that I can book appointments.
   - Acceptance criteria: Email must be unique and valid; the password is stored securely.
   - Priority: High | Story points: 3

3. **Login and logout**
   As a patient, I want to log in and log out of the portal, so that I can manage my bookings securely.
   - Acceptance criteria: Login gives access to the patient dashboard; logout ends the session.
   - Priority: High | Story points: 2

4. **Book an appointment**
   As a patient, I want to book an hour-long appointment with a doctor, so that I can consult with them.
   - Acceptance criteria: Only the doctor's available time slots can be selected; double booking is prevented; a confirmation is shown.
   - Priority: High | Story points: 5

5. **View upcoming appointments**
   As a patient, I want to view my upcoming appointments, so that I can prepare for them.
   - Acceptance criteria: Appointments are listed by date and time with the doctor's name.
   - Priority: Medium | Story points: 2

## Doctor User Stories

1. **Doctor login and logout**
   As a doctor, I want to log in and log out of the portal, so that I can manage my appointments while keeping patient data protected.
   - Acceptance criteria: Login opens the doctor dashboard; logout ends the session.
   - Priority: High | Story points: 2

2. **View appointment calendar**
   As a doctor, I want to view my appointment calendar, so that I can stay organized.
   - Acceptance criteria: Appointments are displayed by day with patient name and time.
   - Priority: High | Story points: 3

3. **Mark unavailability**
   As a doctor, I want to mark my unavailable time slots, so that patients only see the times I am available.
   - Acceptance criteria: Blocked slots are not offered to patients when booking.
   - Priority: High | Story points: 3

4. **Update profile**
   As a doctor, I want to update my profile with my specialization and contact information, so that patients have up-to-date information.
   - Acceptance criteria: Changes are saved and shown in the public doctor list.
   - Priority: Medium | Story points: 2

5. **View patient details**
   As a doctor, I want to view the details of patients with upcoming appointments, so that I can be prepared for each consultation.
   - Acceptance criteria: Only patients with an appointment with that doctor are visible.
   - Priority: Medium | Story points: 3
