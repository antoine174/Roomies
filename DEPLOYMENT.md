# Rommies — How Deployment Works

This guide explains how Rommies is hosted on AWS and how GitHub automatically tests and deploys it when you push code.

---

## 1. Where Everything Lives

Think of the app in **4 parts**:

1. **Frontend (React website)** → Stored in **Amazon S3** and delivered fast over **HTTPS** using **Amazon CloudFront**.
2. **Backend (Spring Boot API)** → Packaged into a **Docker container**, saved in **Amazon ECR**, and run on an **Amazon EC2** virtual server (with **CloudFront** in front of it so it also has **HTTPS**).
3. **Database** → **Amazon RDS (PostgreSQL)** stores all users, listings, and habits. Tables are created automatically when the backend starts.
4. **Login & Images** → **Firebase** handles Google Sign-In, and **Cloudinary** stores uploaded photos.

```text
User's Browser
   ├──► CloudFront ──► S3 (Website UI)
   ├──► CloudFront ──► EC2 Docker Container (Backend API) ──► RDS (PostgreSQL)
   └──► Firebase (Google Sign-In)
```

---

## 2. What Happens When You Push Code (CI / CD)

There are two automatic workflows in `.github/workflows/`:

### CI — Automatic Checks (`ci.yml`)
Runs on every push or pull request to `main` or `milestone_*` to catch bugs before anything goes live:
- **Backend**: Starts a temporary test database, runs all tests, and checks code coverage.
- **Frontend**: Checks for lint/TypeScript errors and makes sure the website builds.
- **Docker**: Checks that the backend Docker image builds without errors.

### CD — Automatic Deployment (`cd-aws.yml`)
Runs on pushes to `main` or `SCRUM-70/deployment` **only if CI passes**:
1. **Deploys Backend**: Builds the backend Docker image, uploads it to AWS ECR, connects to the EC2 server over SSH, and restarts the running container with the new version.
2. **Deploys Frontend**: Builds the React app, uploads the files to S3, and clears the CloudFront cache so users immediately see the latest version.

---

## 3. How Firebase Login Works in Production

1. The user clicks **Sign in with Google** on the website (configured using the `VITE_FIREBASE_*` settings).
2. Firebase logs the user in and gives the browser a temporary **ID Token**.
3. Every time the website calls the backend API (`VITE_API_URL`), it sends that token in the request header.
4. The backend uses `FIREBASE_SERVICE_ACCOUNT_JSON` (the Firebase Admin key) to verify that the token is real.

> **Important:** In **Firebase Console → Authentication → Settings → Authorized domains**, your frontend CloudFront domain must be listed, otherwise Google Sign-In will show `auth/unauthorized-domain`.

---

## 4. What We Changed in the Codebase

Only a few small changes were needed so the app works both locally and on AWS:
- **`backend/Dockerfile`**: Instructions for packaging the Java backend into a Docker container.
- **`backend/src/main/resources/application.properties`**, **`CorsConfig.java`**, **`FirebaseConfig.java`**: Instead of hardcoding `localhost` passwords and URLs, the backend now reads them from environment variables in production (and still falls back to your local setup when running on your laptop).
- **`.gitignore`**: Stopped ignoring `frontend/package.json` and `frontend/package-lock.json` so GitHub Actions can install frontend packages.

---

## 5. GitHub Secrets & Variables (What Each One Does)

These are stored in **GitHub Repo → Settings → Secrets and variables → Actions** so passwords and keys are never written in code.

### Secrets (Hidden / Encrypted)
| Name | What it is |
| :--- | :--- |
| `AWS_ACCESS_KEY_ID` & `AWS_SECRET_ACCESS_KEY` | Login keys that let GitHub Actions upload files to AWS (ECR, S3, CloudFront). |
| `EC2_SSH_KEY` | Private `.pem` key that lets GitHub Actions connect to the EC2 server to restart the backend. |
| `SPRING_DATASOURCE_PASSWORD` | Password for the RDS PostgreSQL database. |
| `FIREBASE_SERVICE_ACCOUNT_JSON` | Private Firebase Admin key so the backend can verify user logins. |
| `CLOUDINARY_API_KEY` & `CLOUDINARY_API_SECRET` | Private keys for uploading images to Cloudinary. |
| `VITE_FIREBASE_API_KEY` | Firebase Web App key used when building the frontend. |

### Variables (Non-secret Settings)
| Name | What it is |
| :--- | :--- |
| `AWS_REGION` | The AWS region where everything lives (e.g. `eu-north-1`). |
| `AWS_ECR_REPOSITORY` | Name of the Docker repository in ECR (`rommies-backend`). |
| `EC2_HOST` & `EC2_USER` | Address of the EC2 server and its login username (`ubuntu`). |
| `SPRING_DATASOURCE_URL` & `SPRING_DATASOURCE_USERNAME` | Address and username of the RDS PostgreSQL database. |
| `CORS_ALLOWED_ORIGINS` | The frontend CloudFront URL allowed to call the backend (`https://...cloudfront.net`). |
| `CLOUDINARY_CLOUD_NAME` | Your Cloudinary account name. |
| `AWS_S3_BUCKET` | Name of the S3 bucket holding the frontend files (`rommies-frontend`). |
| `AWS_CLOUDFRONT_DISTRIBUTION_ID` | ID of the frontend CloudFront distribution (used to clear cache after each deploy). |
| `VITE_API_URL` | The HTTPS CloudFront URL of the backend API. |
| `VITE_FIREBASE_*` | Public Firebase project settings used when building the frontend (`AUTH_DOMAIN`, `PROJECT_ID`, `STORAGE_BUCKET`, `MESSAGING_SENDER_ID`, `APP_ID`). |

---

## 6. Good to Know

- **Frontend variables are baked in at build time**: If you change `VITE_API_URL` or any `VITE_FIREBASE_*` value in GitHub, re-run **Actions → CD - Deploy to AWS** so the website rebuilds with the new value.
- **Viewing backend logs**: In AWS Console, open **EC2 → Instances → `rommies-backend` → Connect** and run `docker logs rommies-backend --tail 50`.
