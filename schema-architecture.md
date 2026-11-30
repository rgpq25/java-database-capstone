# Smart Clinic – Architecture Design

## Section 1: Architecture Summary

The Smart Clinic application is a three-tier web application built with Spring Boot. The presentation tier holds the Thymeleaf templates and the REST API consumers. The application tier holds the controllers, services and business logic. The data tier holds the MySQL and MongoDB databases. It uses both MVC and REST controllers. The Admin and Doctor dashboards are served through Thymeleaf templates, while the other modules (appointments, patient dashboard and patient records) are exposed as REST APIs that return JSON.

The application uses two databases. MySQL stores structured, relational data such as patients, doctors, appointments and admin records, accessed through Spring Data JPA entities. MongoDB stores prescriptions, which are flexible, document-based data, accessed through Spring Data MongoDB document models.

All controllers send requests through a shared service layer that holds the business logic. The service layer then calls the appropriate repositories (JPA for MySQL, MongoDB repositories for MongoDB). This separation of concerns keeps the system easy to maintain, test and scale.

## Section 2: Numbered Flow of Data and Control

1. **User interface:** A user opens a Thymeleaf-based page (AdminDashboard or DoctorDashboard), or a client such as the Appointments or Patient modules calls a REST API.
2. **Controller layer:** The request is routed to the matching controller. Thymeleaf controllers handle requests that return HTML views, and REST controllers handle API calls that return JSON.
3. **Service layer:** The controller delegates to the service layer, which applies business rules and validations (for example, checking doctor availability before booking an appointment) and coordinates work across entities.
4. **Repository layer:** The service layer calls the right repository. MySQL repositories use Spring Data JPA, and the MongoDB repository uses Spring Data MongoDB.
5. **Database access:** Each repository talks to its database. MySQL handles relational data (patients, doctors, appointments, admin), and MongoDB handles document data (prescriptions).
6. **Model binding:** The retrieved data is mapped into Java model classes: `@Entity` classes for MySQL and `@Document` classes for MongoDB.
7. **Application models in use:** The models are returned to the client. In MVC flows they are added to the model and rendered as HTML by Thymeleaf. In REST flows they are serialized to JSON and sent in the HTTP response.
