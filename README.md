# CourseAdvisor — Intelligent Academic Planning System

An intelligent academic planning application designed to calculate optimal, personalized semester schedules for college students. CourseAdvisor pairs a **Backward Chaining Prerequisite Graph Engine (DAG)** with a **Mamdani Fuzzy Inference System** to generate structured, low-stress academic roadmaps tailored to individual student confidence and course difficulty ratings.

Developed using the **BS Fisheries Prospectus of Mindanao State University at Naawan (MSU Naawan, effective AY 2025–2026, 183 total units)** as the official curriculum reference dataset.

---

## 1. Project Architecture & Folder Separation

The project is structured into dedicated **Frontend** and **Backend** directories:

```
CourseAdvisor/
├── backend/                  # PostgreSQL Database & Express REST API Server
│   ├── .env                  # DB connection configuration (PostgreSQL 18)
│   ├── package.json
│   └── src/
│       ├── server.js         # REST API server (Curriculum, Courses, Students, Plans)
│       └── db/
│           ├── index.js      # pg Connection Pool
│           ├── schema.sql    # Relational schema (tables, constraints, indexes)
│           ├── seed.sql      # MSU Naawan BS Fisheries curriculum seed data
│           └── generate_seed.js
│
├── frontend/                 # Native Android Client (Jetpack Compose + Material 3)
│   ├── app/                  # UI, ViewModels, Theme, Navigation, Room / SQLCipher
│   ├── core/                 # Core engine (DAG Graph, Mamdani Fuzzy, AES-256-GCM)
│   ├── build.gradle.kts
│   ├── settings.gradle.kts
│   └── gradlew / gradlew.bat
│
└── README.md
```

---

## 2. Database Configuration (PostgreSQL & pgAdmin)

The backend connects directly to local PostgreSQL:

* **Database Name**: `course_advisor`
* **Host**: `localhost`
* **Port**: `5432`
* **Superuser**: `postgres`
* **Password / PIN**: `21122121`

### Database Tables:
* **`curriculums`**: Degree metadata, institution name, effective academic year, total units.
* **`courses`**: Course code, title, lecture units, lab units, total units, year level, semester, difficulty.
* **`prerequisites`**: Forward and backward prerequisite dependency links.
* **`students`**: Student profile, degree program, year level, confidence level.
* **`student_course_statuses`**: Grades (`1.00`-`3.00`, `Passed`), completion terms, and completion statuses.
* **`course_difficulties`**: User-rated difficulty overrides.
* **`shared_plans`**: Encrypted academic roadmaps and snapshots.

### Running Database Migrations / Re-seeding:
```bash
cd backend
npm run seed
```

---

## 3. Running the Backend Server

```bash
cd backend
npm install
npm start
```
The server will be accessible at `http://localhost:5000` with the following endpoints:
* `GET /api/health` — Database connection and server status
* `GET /api/curriculum` — Full curriculum with course dependencies
* `GET /api/courses` — All courses
* `POST /api/courses` — Create new course
* `PUT /api/courses/:id` — Update course details & prerequisites
* `DELETE /api/courses/:id` — Remove course
* `GET /api/students/:id` — Student profile
* `PUT /api/students/:id` — Update student profile
* `GET /api/students/:id/status` — Student transcript and progress
* `POST /api/students/:id/status` — Record grade or completion status
* `POST /api/auth/login` — Student authentication with PBKDF2-HMAC-SHA256
* `POST /api/auth/register` — Register a new student account
* `POST /api/auth/reset-password` — Secure password recovery & update
* `GET /api/plans` — Stored roadmap plans
* `POST /api/plans` — Save academic plan

---

## 4. Mobile Application & Authentication (Android / iOS Design)

The CourseAdvisor mobile client is built with **Jetpack Compose + Material 3**, tailored for modern mobile devices (Android & iOS design aesthetics):
* **Academic Calming Color Palette**: Navy blue (`#1D4ED8`, `#1E40AF`), ice blue (`#EFF6FF`), crisp white, and subtle warm amber accents (`#D97706`).
* **Clean & Professional UI**: Fluid cards, accessibility modes, modern typography, and responsive scrolling across diverse mobile screen sizes.

### Default Student Credentials:
* **Student ID / Email**: `student_default` or `scholar@msunaawan.edu.ph`
* **Default Password**: `Advisor2025!`
* **One-Tap Quick Fill**: Tap **"Quick Fill"** on the login screen to automatically populate demo credentials.

### Authentication & Account Features:
* **Interactive Validation**: Validates empty fields, format correctness, and wrong password attempts with clear error feedback.
* **Password Security**: Password hidden by default with a show/hide toggle, PBKDF2-HMAC-SHA256 cryptographic salted hashing, and memory protection.
* **Remember Me**: Remembers the student session across restarts using encrypted preferences.
* **Password Recovery**: Click **"Forgot Password?"** to reset the password directly via dialog.
* **Student Registration**: Click **"Don't have an account? Create Account"** to create a personalized student account.
* **Sign Out**: Available in the top bar and under **Settings > Student Profile**.

### Accessing Admin Tools (Hidden 5-Click Logo Entry & Role-Based Authentication):
* Admin access is completely hidden from regular users (no Admin buttons, tabs, or cards appear in the student interface).
* Tap the **CourseAdvisor** logo **5 consecutive times** (with less than 2 seconds between taps) to open the **Admin Portal Sign In** screen.
* **Seeded Admin Username / Email**: `admin` or `admin@msunaawan.edu.ph`
* **Seeded Admin Password**: `Admin2025!` (stored as a PBKDF2-HMAC-SHA256 salted hash in the database; only accounts with `role = 'ADMIN'` are permitted).

---

## 5. Certificate of Registration (COR) Scanner & OCR Extraction

CourseAdvisor includes a real-time, on-device **Certificate of Registration (COR) Scanner** powered by Google ML Kit and local PDF rendering.

### Capabilities:
1. **Camera Scanning & File Uploads**:
   - **Camera Capture**: High-resolution document capture with live positioning guides and auto-rotation EXIF handling.
   - **File Upload**: Supports **JPG**, **JPEG**, **PNG**, and **PDF** documents directly from device storage.
   - **Reference Sample Loader**: Built-in 1-tap loader for the MSU Naawan BS Fisheries sample document.
2. **On-Device OCR & Data Extraction**:
   - **Student Profile**: Student Name, Student ID Number, Degree Program, Academic Year, Semester, Scholarship, Date Printed.
   - **Enrolled Subjects Table**: Robust multi-row tabular extraction recognizing Subject Code (e.g. `FIS130`, `FIS134`, `FIS150`), Section (e.g. `FIS3 - C`), Units (e.g. `3`), Description (`Aquaculture 2`, `Fish Genetics and Breeding`, `Fisheries Statistics`), Schedule (`TH 07:00am-09:30am`), and Room (`TBA`).
   - **Registration Summary**: Total Subjects (`3`), Total Units (`9.0`).
3. **Curriculum Cross-Referencing**:
   - Matches scanned subject codes against the active CourseAdvisor degree catalog (`curriculum_msu_naawan_bs_fisheries.json`).
   - Flags uncatalogued or low-confidence codes with warning indicators for manual verification.
4. **Review & Verification Screen**:
   - Interactive verification UI before any records are committed to the database.
   - Edit personal details or subject information (code, section, units, schedule, room).
   - Add missing subjects manually or delete misdetected rows.
   - Expandable document preview thumbnail for side-by-side verification.
5. **Academic Planning & Enrollment Integrity**:
   - Extracted subjects are strictly registered as **`CURRENTLY ENROLLED` (`CourseStatus.IN_PROGRESS`)**, preventing accidental marking as completed.
   - Prevents duplicate entries on re-scans.
   - Instantly updates enrolled load, semester schedule, and workload / stress meter analysis in the student dashboard.
6. **Data Privacy & Security**:
   - 100% on-device processing via Google ML Kit. No student documents or personal records are sent to external cloud servers.

---

## 6. Smart Semester Planner (Primary Application Feature)

The **Smart Semester Planner** is the central, intelligent academic planning functionality of CourseAdvisor. It eliminates the need for manual subject-by-subject picking by automatically generating three personalized, academically valid semester schedule alternatives based on the student's records, prerequisites, degree requirements, preferred workload, and confidence ratings.

### Three Distinct Schedule Alternatives:
1. **Balanced Plan** *(Recommended)*:
   - Harmonizes degree progress with a manageable cognitive load.
   - Constrained by Mamdani fuzzy logic recommendation ($16–19$ credit units/term).
   - Prevents clustering multiple high-difficulty subjects ($\ge 6.5$) into the same semester.
2. **Fastest Graduation Plan**:
   - Computes the fastest academically valid trajectory toward graduation.
   - Prioritizes critical-path bottleneck prerequisite subjects that unlock downstream course trees.
   - Utilizes maximum allowable credit hours ($21–24$ units/term) while strictly honoring prerequisite sequence rules.
3. **Light Workload Plan**:
   - Designed for working students or those requiring a less stressful, manageable schedule.
   - Caps semester credit hours ($12–15$ units/term) and restricts difficult subjects to a maximum of 1 per term.
   - Spreads coursework across extended semesters to maintain low academic stress ($\le 45\%$).

### Key Capabilities:
- **Intelligent Workload Evaluation**: Integrates Mamdani Fuzzy Inference with inputs from Student Confidence (1–10) and Course Difficulty (1–10). Evaluates semester stress ratings and classifies workloads into **Green (Balanced Workload)**, **Amber (Challenging Workload)**, and **Red (Overload Risk)**.
- **Strict Prerequisite & DAG Integrity**: Integrates the Backward Chaining Inference Engine to ensure that no subject is ever scheduled before all of its required prerequisites have been completed.
- **Transparent Human Explanations**: Explains exactly why each subject is recommended for a specific semester (e.g. prerequisite completed, unlocks key downstream courses, currently enrolled in active term, or foundational sequence).
- **Interactive Schedule Comparison & Customization**: Side-by-side alternative comparison, graduation date projections (e.g., June 2028), confidence sliders, target graduation year controls, and one-tap **"Apply & Save Schedule"** persistence in the encrypted local Room database.
- **Dashboard Integration**: Elevated to the primary hero section on the CourseAdvisor home dashboard, providing immediate visibility into academic progress, current standing, standing milestone, and alternative plan metrics.



