# GEMINI Project Context: ERD_generator

## Project Overview

This project is a Java-based web application built with the Spring Boot framework. Its primary purpose is to function as an **ERD (Entity-Relationship Diagram) and Relational Model generator**.

The application receives a custom textual language as input, which defines the components of an ERD. It then parses this input to construct an internal ERD model. This model can subsequently be transformed into a standard relational database schema (schemaTables and columns). The system also includes functionality to visualize both the ERD and the final relational model.

The architecture is modular, with distinct components for handling web requests, parsing the input language, managing the core ERD engine, transforming the ERD into a relational model, and generating visualizations.

**Key Technologies:**
*   Java 21
*   Spring Boot 3
*   Apache Maven
*   Selenium (for testing)

## Building and Running

This is a standard Maven project. The included Maven Wrapper (`mvnw`) should be used for all commands to ensure version consistency.

*   **To run the application:**
    ```bash
    ./mvnw spring-boot:run
    ```
    The application will start and be accessible at `http://localhost:8080`. The main endpoint for submitting commands is `/command`.

*   **To build the project (compile and package):**
    ```bash
    ./mvnw clean install
    ```
    This will generate a JAR file in the `target/` directory.

*   **To run tests:**
    ```bash
    ./mvnw test
    ```

## Development Conventions

*   **Modular Design:** The codebase is organized into distinct packages based on functionality (e.g., `parser`, `ERDEngine`, `transformer`, `relationalModel`, `draw`). New features should follow this modular approach.
*   **DTOs for Data Transfer:** Data Transfer Objects (DTOs) are used extensively, especially in the `application/dto` package, to pass data between different layers of the application (e.g., from the parser to the schema manager, and from the transformer to the visualizer).
*   **RESTful API:** The application exposes its functionality through a REST API. The primary interaction point is the `CommandController`, which accepts POST requests to execute commands.
*   **Strategy Pattern:** The `draw` package utilizes the Strategy pattern (`DrawStrategy`) to allow for different visualization methods (e.g., `ERDDrawStrategy`, `RelationalDrawStrategy`).
