# Rommies - Local Development Setup

To run the application locally, you will need to clone the repository and use separate terminal windows for the frontend and backend.

### 1. Clone the Repository

First, download the project to your local machine and navigate into the root folder.

```bash
git clone https://github.com/antoine174/Rommies.git
cd Rommies
```

### 2. Database (Docker)

Ensure Docker is running on your machine, then start the database in the background.

```bash
cd backend
docker compose up -d
```

### 3. Backend (Spring Boot)

Staying in the same `backend` folder, start the Spring Boot server.

```bash
./mvnw spring-boot:run
```

### 4. Frontend (React + Vite)

Open a **new** terminal window, navigate to the frontend folder, install dependencies, and run the development server.

```bash
cd frontend
npm install
npm run dev
```