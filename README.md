# Rommies

Rommies is a full-stack roommate and shared-housing platform that helps seekers discover listings, match by lifestyle habits, manage booking requests, and interact safely through identity verification and automated scam-alert moderation.

## Demo

https://github.com/user-attachments/assets/fcd258e6-c2c1-43da-8908-30922510c8de


## Key Features

- **Discovery & Map Search**: Browse, filter, and explore listings on an interactive clustered map (`Leaflet`), save favorites, and view listing details, photos, ratings, and comments.
- **Lifestyle & Profiles**: Manage user profiles and lifestyle habits, with public profile views and role-based access (`SEEKER`, `LISTER`, `ADMIN`).
- **Listings & Bookings**: Listers can upload multi-photo listings (via Cloudinary), manage their active listings, and handle seeker booking requests with automated HTML email notifications.
- **Lister Identity Verification**: Listers submit a government ID and verification gesture photos to private cloud storage for admin approval before earning verified status.
- **Trust, Safety & Admin Moderation**: Users can rate, comment on, and report listings or accounts (with rate limiting). A rule-based alert engine evaluates incoming reports by volume and scam severity, surfacing alerts in an admin console supporting account bans, immediate Firebase token revocation, and moderation audit logs.

## Tech Stack

| Layer | Technologies |
| :--- | :--- |
| **Frontend** | React 19, TypeScript, Vite, React Router, Leaflet (`react-leaflet`, `react-leaflet-cluster`), Firebase Auth, Oxlint |
| **Backend** | Java 17, Spring Boot, Spring Security, Spring Data JPA, Spring Mail, Liquibase, Firebase Admin SDK, Cloudinary SDK |
| **Database** | PostgreSQL (Docker locally, Amazon RDS in production) |
| **CI/CD & Cloud** | Docker, GitHub Actions, JaCoCo, AWS (ECR, EC2, S3, CloudFront, RDS) |

## Architecture

```text
Browser (React + Vite)
  ├──► CloudFront ──► S3 (Static Frontend)
  ├──► CloudFront ──► EC2 Docker Container (Spring Boot API) ──► RDS (PostgreSQL)
  └──► Firebase Auth (Google Sign-In)
```

For full production deployment details, GitHub Actions workflows, and required secrets/variables, see [DEPLOYMENT.md](./DEPLOYMENT.md).

## Project Structure

```text
Rommies/
├── backend/                  # Spring Boot REST API, Liquibase migrations, Dockerfile, compose
├── frontend/                 # React + TypeScript + Vite web application
├── .github/workflows/        # CI (tests, lint, build, Docker) & CD (AWS deploy)
└── DEPLOYMENT.md             # AWS architecture and CI/CD guide
```

## Local Development

### Prerequisites

- **Docker** (for local PostgreSQL)
- **Java 17** (Maven wrapper `./mvnw` included)
- **Node.js 22+** and **npm**
- Accounts/keys for **Firebase**, **Cloudinary**, and **SMTP mail** (optional for basic startup; required for auth, uploads, and emails)

### 1. Clone the Repository

```bash
git clone https://github.com/antoine174/Rommies.git
cd Rommies
```

### 2. Configure Environment Variables

Copy the example files and fill in your credentials:

```bash
cp backend/.env.example backend/.env
cp frontend/.env.example frontend/.env
```

> Make sure `FIREBASE_SERVICE_ACCOUNT_JSON` (or your local Firebase service account file) is configured for backend token verification.

### 3. Start PostgreSQL

```bash
cd backend
docker compose up -d
```

### 4. Run the Backend

```bash
cd backend
./mvnw spring-boot:run
```

The API starts on `http://localhost:8080` and applies database migrations automatically via Liquibase.

### 5. Run the Frontend

In a separate terminal:

```bash
cd frontend
npm install
npm run dev
```

The app will be available at `http://localhost:5173`.

## Testing & CI/CD

- **Backend**: `cd backend && ./mvnw verify` (runs unit/integration tests and JaCoCo coverage check)
- **Frontend**: `cd frontend && npm run lint && npm run build` (runs Oxlint, TypeScript check, and Vite build)
- **Automation**: `.github/workflows/ci.yml` validates backend tests, frontend checks, and the Docker build; `.github/workflows/cd-aws.yml` deploys backend images to ECR/EC2 and syncs frontend builds to S3/CloudFront on merges to `main` and `milestone_*`.
