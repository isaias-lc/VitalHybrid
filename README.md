# VitalHybrid

> Desktop application for hybrid training management — strength + cardio in a single platform.

![Java](https://img.shields.io/badge/Java-21-orange?logo=java)
![JavaFX](https://img.shields.io/badge/JavaFX-21-blue)
![Hibernate](https://img.shields.io/badge/Hibernate-6.4-green)
![SQLite](https://img.shields.io/badge/SQLite-3.45-lightgrey?logo=sqlite)
![License](https://img.shields.io/badge/license-Academic-informational)

## Overview

VitalHybrid is a JavaFX desktop application designed for athletes who combine strength
training with cardiovascular exercise. Unlike most fitness apps that focus on a single
discipline, VitalHybrid integrates both into one platform.

**Key features:**

- Register **strength sessions** with exercises, sets, reps, weight and automatic
  volume calculation
- Register **cardio sessions** with distance, duration and real-time pace calculation
- Register **mixed sessions** combining both disciplines in a single workout
- **Exercise catalog** with filtering and custom exercise creation
- **Chronological history** with type filters
- **Statistics screen** with weekly metrics, progression charts based on the Epley
  1RM formula, and personal records
- **Startup dashboard** with a time-based greeting and last session summary
- **Local persistence** — all data stored in SQLite, no cloud, no account required

## Screenshots

<!-- Add screenshots here once uploaded -->

## Architecture

The application follows a strict **layered architecture**:

```
Presentation  →  Service  →  Repository  →  Domain  →  Infrastructure
(JavaFX/FXML)    (business     (Hibernate)   (JPA        (HibernateUtil,
                  logic)                      entities)   DataSeeder)
```

**Design patterns applied:**

| Pattern | Where |
|---------|-------|
| Repository | `GenericRepository<T,ID>` + `AbstractHibernateRepository<T,ID>` |
| MVC | Simple screens (Profile, Catalog, History, Statistics, Dashboard) |
| MVVM | Workout registration screen with reactive JavaFX properties |
| DTO | `SessionSummaryDTO`, `WeeklyStatsDTO`, `ProgressPointDTO` as Java 21 records |
| Singleton | `HibernateUtil` via initialization-on-demand holder |

## Tech Stack

| Technology | Version | Purpose |
|------------|---------|---------|
| Java | 21 LTS | Core language |
| JavaFX | 21 | GUI framework |
| Hibernate ORM | 6.4.4 | Object-relational mapping |
| SQLite | 3.45 | Local database |
| Maven | 3.x | Build & dependency management |
| JUnit 5 | 5.10 | Unit testing |
| Mockito | 5.10 | Mocking framework |
| SLF4J + Logback | 2.0 / 1.4 | Logging |

## Getting Started

### Prerequisites

Java 21 with JavaFX is required. The recommended distribution is
[Liberica Full JDK 21](https://bell-sw.com/pages/downloads/) which includes
JavaFX out of the box.

Verify your installation:

```bash
java -version
```

### Run from source

```bash
git clone https://github.com/TU_USUARIO/VitalHybrid.git
cd VitalHybrid
mvn clean javafx:run
```

### Run the packaged jar

Download the latest release from the
[Releases](https://github.com/TU_USUARIO/VitalHybrid/releases) page and run:

```bash
java -jar vitalhybrid-1.0.0.jar
```

The database is automatically created at `~/vitalhybrid/vitalhybrid.db` on first launch.

## Testing

```bash
mvn test
```

47 unit tests covering `UserServiceImpl`, `WorkoutServiceImpl`,
`StatisticsServiceImpl` and `MetricsCalculator`.

## Project Structure

```
src/
└── main/
    ├── java/com/vitalhybrid/
    │   ├── config/          # HibernateUtil, DataSeeder
    │   ├── domain/
    │   │   ├── enums/       # WorkoutType, WeatherCondition, etc.
    │   │   └── model/       # JPA entities (User, WorkoutSession, ...)
    │   ├── repository/      # GenericRepository + specific interfaces
    │   │   └── impl/        # AbstractHibernateRepository + implementations
    │   ├── service/         # Service interfaces + DTOs
    │   │   └── impl/        # Service implementations
    │   ├── viewmodel/       # MVVM ViewModels (WorkoutSessionViewModel, etc.)
    │   ├── controller/      # JavaFX controllers
    │   └── main/            # Application entry point + Launcher
    └── resources/
        ├── fxml/            # Screen layouts
        ├── styles.css       # Dark theme stylesheet
        ├── hibernate.cfg.xml
        └── logback.xml
```

## Academic Context

This project was developed as the final project (*Trabajo de Fin de Grado*) for the
Higher Technical Certificate in Multiplatform Application Development
(CFGS Desarrollo de Aplicaciones Multiplataforma) at Ilerna Online, June 2026.

## Author

**Isaías León Castro**
