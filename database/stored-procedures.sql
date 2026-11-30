-- Smart Clinic reporting stored procedures (MySQL, database "cms").
-- Load:  docker exec -i cms-mysql mysql -uroot -p<password> cms < database/stored-procedures.sql
-- Usage examples:
--   CALL GetDailyAppointmentReportByDoctor('2025-04-15');
--   CALL GetDoctorWithMostPatientsByMonth(4, 2025);
--   CALL GetDoctorWithMostPatientsByYear(2025);

USE cms;

DROP PROCEDURE IF EXISTS GetDailyAppointmentReportByDoctor;
DROP PROCEDURE IF EXISTS GetDoctorWithMostPatientsByMonth;
DROP PROCEDURE IF EXISTS GetDoctorWithMostPatientsByYear;

DELIMITER $$

-- 1. Daily report: every appointment on the given date, grouped (sorted) by doctor,
--    with the patient's name and phone so the clinic can contact them.
CREATE PROCEDURE GetDailyAppointmentReportByDoctor(
    IN report_date DATE
)
BEGIN
    SELECT
        d.name                    AS doctor_name,
        a.appointment_time,
        CASE a.status
            WHEN 0 THEN 'Scheduled'
            WHEN 1 THEN 'Completed'
            WHEN 2 THEN 'Cancelled'
        END                       AS status,
        p.name                    AS patient_name,
        p.phone                   AS patient_phone
    FROM appointment a
    JOIN doctor d  ON a.doctor_id = d.id
    JOIN patient p ON a.patient_id = p.id
    -- A range on the raw column (instead of DATE(appointment_time) = report_date)
    -- lets MySQL use an index on appointment_time.
    WHERE a.appointment_time >= report_date
      AND a.appointment_time <  report_date + INTERVAL 1 DAY
    ORDER BY d.name, a.appointment_time;
END$$

-- 2. Doctor who saw the most patients in a given month and year.
--    Counts DISTINCT patients, so one patient visiting twice counts once.
CREATE PROCEDURE GetDoctorWithMostPatientsByMonth(
    IN input_month INT,
    IN input_year  INT
)
BEGIN
    DECLARE month_start DATETIME;
    SET month_start = MAKEDATE(input_year, 1) + INTERVAL (input_month - 1) MONTH;

    SELECT
        d.id                         AS doctor_id,
        d.name                       AS doctor_name,
        d.specialty,
        COUNT(DISTINCT a.patient_id) AS patients_seen
    FROM appointment a
    JOIN doctor d ON a.doctor_id = d.id
    WHERE a.appointment_time >= month_start
      AND a.appointment_time <  month_start + INTERVAL 1 MONTH
    GROUP BY d.id, d.name, d.specialty
    ORDER BY patients_seen DESC, d.id
    LIMIT 1;
END$$

-- 3. Doctor who saw the most patients in a given year.
CREATE PROCEDURE GetDoctorWithMostPatientsByYear(
    IN input_year INT
)
BEGIN
    DECLARE year_start DATETIME;
    SET year_start = MAKEDATE(input_year, 1);

    SELECT
        d.id                         AS doctor_id,
        d.name                       AS doctor_name,
        d.specialty,
        COUNT(DISTINCT a.patient_id) AS patients_seen
    FROM appointment a
    JOIN doctor d ON a.doctor_id = d.id
    WHERE a.appointment_time >= year_start
      AND a.appointment_time <  year_start + INTERVAL 1 YEAR
    GROUP BY d.id, d.name, d.specialty
    ORDER BY patients_seen DESC, d.id
    LIMIT 1;
END$$

DELIMITER ;
