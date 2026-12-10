# Ecometrics Java Frontend

This repository contains a separate Java web frontend for the Ecometrics project. It was created from the original [`owoist/FSD-Lab`](https://github.com/owoist/FSD-Lab) project as an independent implementation. **The original FSD-Lab repository and its backend were not changed.**

## What changed from the original project

The original browser interface is built with Next.js, React, and TypeScript/TSX. This copy rebuilds the user interface with **Java, Vaadin Flow, and Spring Boot**. It is a rewrite of the frontend experience, not a line-by-line conversion: React pages and components become Java classes and Vaadin components.

The Java app has its own local web server at `http://localhost:8080`. It calls the existing Express API, normally at `http://localhost:4000`:

- `POST /api/calculate` calculates the monthly footprint and returns its category breakdown and recommendations.
- `GET /api/benchmarks` returns the comparison data.
- `GET`, `POST`, and `DELETE /api/footprints` load, save, and delete a signed-in user's saved months.

The calculation rules, emission factors, benchmark data, MongoDB storage, and API remain in the original FSD-Lab backend. This Java repository does not contain a replacement backend or database.

## Features in this Java frontend

- Ecometrics landing page
- Monthly activity form for electricity, diet, car, motorbike, bus, train, flights, LPG, and household waste
- Result total, category breakdown, and reduction recommendations
- India, World, and USA benchmark display loaded from the existing API
- Save an assessment for a selected month
- Load and delete saved assessments
- Export saved assessments to CSV
- Links to the original login and sign-up page

## How login works

Accounts and passwords still belong to the original Next.js app using Better Auth. This Java app does not create accounts or manage passwords. The existing backend checks the browser's Better Auth session by asking the Next.js service who owns the session cookie. For that reason, keep the original Next.js service running when using saved history.

Sign in at `http://localhost:3000/login`, then return to the Java app at `http://localhost:8080` and reload it before loading or saving history. Use `localhost` consistently for both apps. If history says you are not logged in, sign in again through the original page and reload the Java app.

## What teammates need to install

- **JDK 21** (Vaadin 25 requires Java 21 or later)
- **Maven 3.8 or later**
- **Node.js 24 and npm** for the existing FSD-Lab services and Vaadin's frontend build
- **MongoDB Community Server** running locally, or an accessible MongoDB database
- Git, to clone the two repositories

The original FSD-Lab setup also documents its environment variables and database setup. Follow that README for `backend/.env`, `frontend/.env.local`, and the first-time Better Auth database migration.

## Run both projects locally on a Mac

### 1. Clone both repositories

In Terminal, choose a folder for the projects and run:

```sh
git clone https://github.com/namithg-cse/ecometrics-frontend-java.git
git clone https://github.com/owoist/FSD-Lab.git
```

### 2. Configure and start the original Ecometrics services

Start MongoDB. Configure the environment files as described by the original FSD-Lab README. From inside the `FSD-Lab` folder, install its Node dependencies if needed and start its API and Next.js app:

```sh
npm run install:all
npm run dev
```

Keep this Terminal window open. The API should be at `http://localhost:4000`, and the existing login app at `http://localhost:3000`.

### 3. Start the Java frontend

Open a second Terminal window and run:

```sh
cd ecometrics-frontend-java
mvn spring-boot:run
```

The first Maven run downloads Java dependencies and may take a few minutes. Keep this window open too. Open `http://localhost:8080` in your browser.

### 4. Use the app

Calculate a footprint without logging in. To save or view history, open `http://localhost:3000/login`, sign in, return to `http://localhost:8080`, and reload the Java app.

## Configuration

The Java frontend defaults to the original local service addresses. Override them with environment variables if needed:

```sh
ECOMETRICS_API_URL=http://localhost:4000
ECOMETRICS_LOGIN_URL=http://localhost:3000/login
```

The Java server listens on port `8080` by default. The API and login URLs are configured in `src/main/resources/application.properties`.

## Project files

```text
pom.xml                                      Maven dependencies and Java/Vaadin versions
src/main/java/com/ecometrics/frontend/
  EcometricsApplication.java                 Spring Boot entry point
  MainView.java                              Java UI and page interactions
  ApiClient.java                             Calls the existing Express API
src/main/frontend/themes/ecometrics/
  styles.css                                 Java app theme
src/main/resources/application.properties   Local service addresses and web port
```

## Notes

- The Java app and original Next.js app are separate local servers. Run both, plus the original API and MongoDB, to use the complete experience.
- The Java source does not include TypeScript or TSX files. Vaadin still generates the browser assets needed to display the web interface.
- Emissions are estimates based on the original project's approximate factors; they are intended for awareness, not formal carbon accounting.
- Vaadin version and Java requirements: [Vaadin compatibility guide](https://vaadin.com/docs/latest/compatibility).
