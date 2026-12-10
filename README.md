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

### Windows installation links

Install these before following the Windows run steps:

1. **Git for Windows:** [git-scm.com/download/win](https://git-scm.com/download/win)
2. **JDK 21:** [Eclipse Temurin 21 for Windows](https://adoptium.net/temurin/releases/?version=21). Choose the JDK `.msi` installer for your computer (most Windows laptops use x64). Keep the option to add Java to `PATH` enabled if offered.
3. **Node.js 24 LTS:** [nodejs.org/download](https://nodejs.org/en/download/). Choose the Windows `.msi` installer; it includes npm.
4. **Apache Maven:** [official Maven installation guide](https://maven.apache.org/install.html). Download the binary `.zip`, extract it (for example to `C:\Program Files\Apache\Maven`), then add the extracted `bin` folder to Windows `Path` using **Edit the system environment variables → Environment Variables → Path → New**. Restart PowerShell after changing `Path`.
5. **MongoDB Community Server:** [official Windows installation guide](https://www.mongodb.com/docs/manual/administration/install-community-windows/). In the installer, choose to install MongoDB as a Windows service so it can run in the background. MongoDB Compass is optional; it is only a visual tool for looking at the database.

Open a new PowerShell window and confirm the tools are available:

```powershell
java -version
mvn -v
node -v
npm -v
git --version
```

You should see Java 21, Maven, and Node 24. Vaadin 25's supported technology list requires Java 21 or later and lists Node.js 24 for its frontend build; the original Node backend also runs on this Node installation. See the [Vaadin compatibility guide](https://vaadin.com/docs/latest/compatibility).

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

## Run both projects locally on Windows

These commands are for **PowerShell**. Install the tools above first. In a folder where you keep projects, clone both public repositories:

```powershell
git clone https://github.com/namithg-cse/ecometrics-frontend-java.git
git clone https://github.com/owoist/FSD-Lab.git
```

### 1. Configure the original FSD-Lab environment files

In PowerShell, enter the original project and copy its example environment files:

```powershell
cd .\FSD-Lab
Copy-Item .\backend\.env.example .\backend\.env
Copy-Item .\frontend\.env.example .\frontend\.env.local
```

Open `backend/.env` and make sure it contains:

```env
PORT=4000
MONGODB_URI=mongodb://localhost:27017/ecometrics
FRONTEND_URL=http://localhost:3000
```

Open `frontend/.env.local` and set:

```env
BETTER_AUTH_SECRET=put-a-long-random-secret-here
BETTER_AUTH_URL=http://localhost:3000
NEXT_PUBLIC_API_URL=http://localhost:4000
```

Replace the secret with a private random value. For example, in PowerShell run `node -e "console.log(require('crypto').randomBytes(32).toString('base64'))"` and paste the printed value after `BETTER_AUTH_SECRET=`. Keep `.env` and `.env.local` on your computer; do not upload them to GitHub.

### 2. Start MongoDB and the original services

If MongoDB was installed as a service, open the Windows **Services** app and start **MongoDB Server** if it is not already running. Back in PowerShell, from the `FSD-Lab` folder, install the project dependencies:

```powershell
npm run install:all
```

For the first run only, create the Better Auth tables:

```powershell
cd .\frontend
npx @better-auth/cli migrate
cd ..
```

Now start the original API and Next.js login app:

```powershell
npm run dev
```

Leave this PowerShell window open. The API runs at `http://localhost:4000`; login runs at `http://localhost:3000`.

### 3. Start the Java frontend in a second PowerShell window

Open another PowerShell window, go to the folder where you cloned both projects, then run:

```powershell
cd .\ecometrics-frontend-java
mvn spring-boot:run
```

The first Maven run downloads the Java dependencies and may take a few minutes. Leave this window open and browse to `http://localhost:8080`.

Calculate without logging in. To save or view history, sign in at `http://localhost:3000/login`, then reload the Java app at `http://localhost:8080`.

### Windows troubleshooting

- If PowerShell says `java` or `mvn` is not recognized, reopen PowerShell after installing Java/Maven and adding Maven's `bin` folder to `Path`.
- If MongoDB does not connect, open **Services**, start **MongoDB Server**, then check that `MONGODB_URI` in `backend/.env` uses `mongodb://localhost:27017/ecometrics`.
- Keep the browser addresses on `localhost` for all three apps (`3000`, `4000`, and `8080`); do not switch some to `127.0.0.1`.
- If footprint history reports that you are not logged in, sign in at `localhost:3000/login` and reload the Java app.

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
