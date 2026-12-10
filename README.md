# Ecometrics Java Swing Desktop App

This repository contains the **Java desktop frontend** for the Ecometrics Full Stack Development project. It follows the Java AAT architecture:

```text
Java Swing desktop application → REST API → existing Express backend → existing MongoDB
```

It is a desktop application, not a website. The UI is written in Java Swing. It calls the original project's REST API and does not replace or modify the existing backend or database.

Original project: [owoist/FSD-Lab](https://github.com/owoist/FSD-Lab)

## What was changed

The original frontend is a Next.js, React, TypeScript/TSX web app. This repository rebuilds the frontend as a standalone Java Swing desktop application. It does not mechanically translate TSX; Swing screens and controls provide the same main workflows while the existing Express REST API continues to calculate and store data.

The desktop app calls these existing services:

- `POST http://localhost:4000/api/calculate` — calculate emissions and recommendations
- `GET http://localhost:4000/api/benchmarks` — load benchmark data
- `GET`, `POST`, and `DELETE http://localhost:4000/api/footprints` — load, save, and delete a signed-in user's monthly assessments
- `POST http://localhost:3000/api/auth/sign-in/email` and `/sign-up/email` — sign in or create an account through the existing Better Auth service

The existing backend still owns the emission factors, calculation logic, MongoDB data, and API. The desktop app uses Java's built-in `HttpClient` to make REST calls. Jackson is used to read and write JSON.

## Features

- Monthly input form for electricity, diet, car, motorbike, bus, train, flights, LPG, and household waste
- Footprint total, category breakdown, and reduction recommendations
- India, World, and USA benchmark display
- Create an account or sign in from the desktop app
- Save, list, and delete monthly assessments in the original MongoDB-backed API
- Export loaded history to CSV

## What teammates need to install

- **JDK 21**
- **Maven 3.8 or later**
- **Git**
- **Node.js 20.9 or later** with npm, for the existing FSD-Lab Next.js app and backend
- **MongoDB Community Server**, or access to an existing MongoDB database

The Swing UI is included in the JDK. Teammates do **not** need Vaadin, Spring Boot, JavaFX, or a browser to run this desktop frontend.

### Windows installers

- [Git for Windows](https://git-scm.com/download/win)
- [JDK 21 — Eclipse Temurin](https://adoptium.net/temurin/releases/?version=21): choose the Windows JDK `.msi` installer.
- [Node.js LTS](https://nodejs.org/en/download/): choose the Windows `.msi` installer; npm is included.
- [Apache Maven installation guide](https://maven.apache.org/install.html): download the binary `.zip`, extract it, and add its `bin` folder to Windows `Path`. Reopen PowerShell afterwards.
- [MongoDB Community for Windows](https://www.mongodb.com/docs/manual/administration/install-community-windows/): install it as a Windows service. MongoDB Compass is optional.

Open a new PowerShell window and check that these commands work:

```powershell
java -version
mvn -v
node -v
npm -v
git --version
```

### macOS installers

Install JDK 21, Maven, Node.js LTS, MongoDB Community Server, and Git. If you use Homebrew, Java and Maven can be installed with:

```sh
brew install --cask temurin@21
brew install maven
```

Install Node.js LTS from [nodejs.org](https://nodejs.org/en/download/) and MongoDB Community Server using the [official macOS guide](https://www.mongodb.com/docs/manual/tutorial/install-mongodb-on-os-x/).

Check the tools in a new Terminal window:

```sh
java -version
mvn -v
node -v
npm -v
git --version
```

## Run locally on Windows

Use **PowerShell**. Clone the two public repositories into the same parent folder:

```powershell
git clone https://github.com/namithg-cse/ecometrics-frontend-java.git
git clone https://github.com/owoist/FSD-Lab.git
```

### 1. Set up the existing FSD-Lab backend and login service

Install and start MongoDB. During MongoDB installation, enable its Windows service. Then configure the existing project's environment files:

```powershell
cd .\FSD-Lab
Copy-Item .\backend\.env.example .\backend\.env
Copy-Item .\frontend\.env.example .\frontend\.env.local
```

Set `backend/.env` to:

```env
PORT=4000
MONGODB_URI=mongodb://localhost:27017/ecometrics
FRONTEND_URL=http://localhost:3000
```

Set `frontend/.env.local` to:

```env
BETTER_AUTH_SECRET=your-private-random-secret
BETTER_AUTH_URL=http://localhost:3000
NEXT_PUBLIC_API_URL=http://localhost:4000
```

Generate a private secret in PowerShell with this command, then paste the output in place of `your-private-random-secret`:

```powershell
node -e "console.log(require('crypto').randomBytes(32).toString('base64'))"
```

Keep `.env` and `.env.local` on your computer. Do not commit them to GitHub. Install the original project's packages:

```powershell
npm run install:all
```

Create the Better Auth database tables once:

```powershell
cd .\frontend
npx @better-auth/cli migrate
cd ..
```

Start the existing API and login service:

```powershell
npm run dev
```

Leave this window open. The API runs at `http://localhost:4000` and Better Auth runs at `http://localhost:3000`.

### 2. Start the Swing desktop app

Open a second PowerShell window. From the folder containing both cloned repositories, run:

```powershell
cd .\ecometrics-frontend-java
mvn compile exec:java
```

Maven downloads the Java dependencies the first time. The Ecometrics desktop window opens when the command finishes building and starts the app. Keep both PowerShell windows open while using it.

## Run locally on macOS

Clone both public repositories into the same parent folder:

```sh
git clone https://github.com/namithg-cse/ecometrics-frontend-java.git
git clone https://github.com/owoist/FSD-Lab.git
```

Start MongoDB, then configure the original FSD-Lab `backend/.env` and `frontend/.env.local` as shown in the Windows setup above. In Terminal 1, from `FSD-Lab`, install dependencies and start the original services:

```sh
npm run install:all
cd frontend && npx @better-auth/cli migrate && cd ..
npm run dev
```

Keep Terminal 1 open. In Terminal 2, from the folder where you cloned the two repositories, run:

```sh
cd ecometrics-frontend-java
mvn compile exec:java
```

## Using the desktop app

1. Enter monthly activity and select **Calculate footprint**. Calculation and benchmark requests use the existing REST API.
2. Choose **Sign in / Create account** in the app header to use the original Better Auth service.
3. Save an assessment for the selected `YYYY-MM` month. Use the Saved history tab to refresh, delete, or export saved records.

Keep using `localhost` for the local services. The desktop app defaults to `http://localhost:4000` for the API and `http://localhost:3000/api/auth` for Better Auth.

## Configuration

Override the service URLs with environment variables if needed:

```text
ECOMETRICS_API_URL=http://localhost:4000
ECOMETRICS_AUTH_URL=http://localhost:3000/api/auth
```

The existing backend's `FRONTEND_URL` must point to the Next.js/Better Auth service because its protected footprint routes use that service to validate the session cookie. No backend code change is required.

## Project structure

```text
pom.xml
src/main/java/com/ecometrics/desktop/
  EcometricsDesktopApp.java   Swing window, forms, tabs, and actions
  ApiClient.java              REST and Better Auth HTTP client
```

## Hosting and sharing

This repository is public so teammates can clone the source. The Java Swing app is run on each teammate's computer; it is not deployed as a website. Each computer must be able to reach the existing backend and Better Auth service. If the team needs to use one shared online backend, that backend and its MongoDB database must be hosted separately and the desktop app's service URLs configured to point to them.

Emissions are estimates based on the original project's approximate factors, intended for awareness rather than formal carbon accounting.
