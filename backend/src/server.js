const express = require('express');
const cors = require('cors');
const crypto = require('crypto');
const path = require('path');
require('dotenv').config();

const db = require('./db');

const app = express();
const PORT = process.env.PORT || 5000;
const SESSION_SECRET = process.env.SESSION_SECRET || crypto.randomBytes(32).toString('hex');
const SESSION_TTL_MS = 8 * 60 * 60 * 1000; // 8 hours
const revokedTokens = new Set();

app.use(cors());
app.use(express.json());
app.use(express.static(path.join(__dirname, '..', 'public')));

// -----------------------------------------------------------------------------
// Session Token & Role-Based Access Control (RBAC) Utilities
// -----------------------------------------------------------------------------
function hashPassword(password, salt) {
    return crypto.pbkdf2Sync(password, salt, 12000, 32, 'sha256').toString('base64');
}

function issueSessionToken(user) {
    const payload = {
        sub: user.student_id,
        email: user.email,
        role: (user.role || 'STUDENT').toUpperCase(),
        iat: Date.now(),
        exp: Date.now() + SESSION_TTL_MS,
        jti: crypto.randomBytes(12).toString('hex')
    };
    const encodedPayload = Buffer.from(JSON.stringify(payload)).toString('base64url');
    const signature = crypto
        .createHmac('sha256', SESSION_SECRET)
        .update(encodedPayload)
        .digest('base64url');
    return `${encodedPayload}.${signature}`;
}

function verifySessionToken(token) {
    if (!token || typeof token !== 'string' || revokedTokens.has(token)) {
        return null;
    }
    const parts = token.split('.');
    if (parts.length !== 2) return null;
    const [encodedPayload, signature] = parts;
    const expectedSig = crypto
        .createHmac('sha256', SESSION_SECRET)
        .update(encodedPayload)
        .digest('base64url');
    const sigBuf = Buffer.from(signature);
    const expBuf = Buffer.from(expectedSig);
    if (sigBuf.length !== expBuf.length || !crypto.timingSafeEqual(sigBuf, expBuf)) {
        return null;
    }
    try {
        const payload = JSON.parse(Buffer.from(encodedPayload, 'base64url').toString('utf8'));
        if (!payload.exp || Date.now() > payload.exp) {
            return null;
        }
        return payload;
    } catch {
        return null;
    }
}

function extractToken(req) {
    const authHeader = req.headers.authorization || '';
    if (authHeader.startsWith('Bearer ')) {
        return authHeader.slice(7).trim();
    }
    return req.headers['x-session-token'] || null;
}

function authenticateToken(req, res, next) {
    const token = extractToken(req);
    const session = verifySessionToken(token);
    if (!session) {
        return res.status(401).json({ error: 'Authentication required. Please sign in with a valid session.' });
    }
    req.user = session;
    req.sessionToken = token;
    next();
}

async function requireAdmin(req, res, next) {
    const token = extractToken(req);
    const session = verifySessionToken(token);
    if (!session) {
        return res.status(401).json({ error: 'Administrator authentication required.' });
    }
    if ((session.role || '').toUpperCase() !== 'ADMIN') {
        return res.status(403).json({ error: 'Access denied. Only accounts with the Admin role can access the Admin Portal.' });
    }
    // Re-validate against the database so revoked or demoted roles cannot bypass backend checks
    try {
        const result = await db.query(
            'SELECT student_id, email, role FROM students WHERE student_id = $1 LIMIT 1',
            [session.sub]
        );
        if (result.rows.length === 0 || (result.rows[0].role || '').toUpperCase() !== 'ADMIN') {
            return res.status(403).json({ error: 'Access denied. Administrator permissions could not be verified.' });
        }
        req.user = session;
        req.sessionToken = token;
        next();
    } catch (err) {
        return res.status(500).json({ error: err.message });
    }
}

// Ensure schema role column and seeded Admin record exist on startup
async function ensureRoleSchemaAndAdminAccount() {
    try {
        await db.query("ALTER TABLE students ADD COLUMN IF NOT EXISTS role VARCHAR(50) NOT NULL DEFAULT 'STUDENT'");
        await db.query(`
            INSERT INTO students (student_id, email, password_hash, password_salt, student_name, degree_program, curriculum_version, current_year_level, current_semester, confidence_level, role)
            VALUES ('admin', 'admin@msunaawan.edu.ph', '3idZtdz5XOT3rgyMuvq6pnElBtG/KtsXAJkCNFYkVNw=', 'c2VjdXJlYWRtaW5zYWx0MQ==', 'Curriculum Administrator', 'Bachelor of Science in Fisheries', 'AY 2025-2026', 1, '1st Semester', 7.0, 'ADMIN')
            ON CONFLICT (student_id) DO UPDATE SET role = 'ADMIN'
        `);
    } catch (err) {
        // Ignore if database is not yet initialized
    }
}
ensureRoleSchemaAndAdminAccount();

// -----------------------------------------------------------------------------
// Health Check
// -----------------------------------------------------------------------------
app.get('/api/health', async (req, res) => {
    try {
        const result = await db.query('SELECT NOW() AS current_time, current_database() AS db_name');
        res.json({
            status: 'ok',
            message: 'CourseAdvisor backend API is running',
            database: result.rows[0].db_name,
            serverTime: result.rows[0].current_time
        });
    } catch (err) {
        res.status(500).json({ status: 'error', error: err.message });
    }
});

// -----------------------------------------------------------------------------
// 1. Curriculum Endpoints
// -----------------------------------------------------------------------------
app.get('/api/curriculum', async (req, res) => {
    try {
        const currResult = await db.query('SELECT * FROM curriculums LIMIT 1');
        const curriculum = currResult.rows[0] || {};

        const coursesResult = await db.query(`
            SELECT c.*, 
                   COALESCE(
                       json_agg(p.prerequisite_code) FILTER (WHERE p.prerequisite_code IS NOT NULL),
                       '[]'
                   ) AS prerequisites
            FROM courses c
            LEFT JOIN prerequisites p ON c.id = p.course_id
            GROUP BY c.id
            ORDER BY c.year_level, c.semester, c.code
        `);

        res.json({
            degreeProgram: curriculum.degree_program || 'Bachelor of Science in Fisheries',
            institution: curriculum.institution || 'Mindanao State University at Naawan',
            effectiveAY: curriculum.effective_ay || 'AY 2025-2026',
            totalUnits: curriculum.total_units || 183,
            courseCount: coursesResult.rows.length,
            courses: coursesResult.rows
        });
    } catch (err) {
        res.status(500).json({ error: err.message });
    }
});

// -----------------------------------------------------------------------------
// 2. Courses Endpoints (CRUD)
// -----------------------------------------------------------------------------
app.get('/api/courses', async (req, res) => {
    try {
        const result = await db.query(`
            SELECT c.*, 
                   COALESCE(
                       json_agg(p.prerequisite_code) FILTER (WHERE p.prerequisite_code IS NOT NULL),
                       '[]'
                   ) AS prerequisites
            FROM courses c
            LEFT JOIN prerequisites p ON c.id = p.course_id
            GROUP BY c.id
            ORDER BY c.year_level, c.semester, c.code
        `);
        res.json(result.rows);
    } catch (err) {
        res.status(500).json({ error: err.message });
    }
});

app.get('/api/courses/:id', async (req, res) => {
    try {
        const { id } = req.params;
        const result = await db.query(`
            SELECT c.*, 
                   COALESCE(
                       json_agg(p.prerequisite_code) FILTER (WHERE p.prerequisite_code IS NOT NULL),
                       '[]'
                   ) AS prerequisites
            FROM courses c
            LEFT JOIN prerequisites p ON c.id = p.course_id
            WHERE c.id = $1 OR c.code = $1
            GROUP BY c.id
        `, [id]);

        if (result.rows.length === 0) {
            return res.status(404).json({ error: 'Course not found' });
        }
        res.json(result.rows[0]);
    } catch (err) {
        res.status(500).json({ error: err.message });
    }
});

app.post('/api/courses', requireAdmin, async (req, res) => {
    const client = await db.pool.connect();
    try {
        await client.query('BEGIN');
        const {
            id, code, title, lectureUnits, labUnits, totalUnits,
            curriculumTerm, yearLevel, semester, defaultDifficulty,
            isMandatoryElective, electiveNotes, courseDescription, prerequisites
        } = req.body;

        const courseId = id || code;

        const insertQuery = `
            INSERT INTO courses (
                id, code, title, lecture_units, lab_units, total_units,
                curriculum_term, year_level, semester, default_difficulty,
                is_mandatory_elective, elective_notes, course_description
            ) VALUES ($1, $2, $3, $4, $5, $6, $7, $8, $9, $10, $11, $12, $13)
            RETURNING *
        `;
        const values = [
            courseId, code, title, lectureUnits || 0, labUnits || 0, totalUnits || 0,
            curriculumTerm || `YEAR${yearLevel || 1}_SEM${semester || 1}`,
            yearLevel || 1, semester || 1, defaultDifficulty || 5.0,
            !!isMandatoryElective, electiveNotes || null, courseDescription || null
        ];

        const courseResult = await client.query(insertQuery, values);

        if (Array.isArray(prerequisites) && prerequisites.length > 0) {
            for (const pCode of prerequisites) {
                await client.query(
                    'INSERT INTO prerequisites (course_id, prerequisite_code) VALUES ($1, $2)',
                    [courseId, pCode]
                );
            }
        }

        await client.query('COMMIT');
        res.status(201).json(courseResult.rows[0]);
    } catch (err) {
        await client.query('ROLLBACK');
        res.status(500).json({ error: err.message });
    } finally {
        client.release();
    }
});

app.put('/api/courses/:id', requireAdmin, async (req, res) => {
    const client = await db.pool.connect();
    try {
        await client.query('BEGIN');
        const { id } = req.params;
        const {
            title, lectureUnits, labUnits, totalUnits,
            curriculumTerm, yearLevel, semester, defaultDifficulty,
            isMandatoryElective, electiveNotes, courseDescription, prerequisites
        } = req.body;

        const updateQuery = `
            UPDATE courses SET
                title = COALESCE($2, title),
                lecture_units = COALESCE($3, lecture_units),
                lab_units = COALESCE($4, lab_units),
                total_units = COALESCE($5, total_units),
                curriculum_term = COALESCE($6, curriculum_term),
                year_level = COALESCE($7, year_level),
                semester = COALESCE($8, semester),
                default_difficulty = COALESCE($9, default_difficulty),
                is_mandatory_elective = COALESCE($10, is_mandatory_elective),
                elective_notes = COALESCE($11, elective_notes),
                course_description = COALESCE($12, course_description)
            WHERE id = $1 OR code = $1
            RETURNING *
        `;
        const values = [
            id, title, lectureUnits, labUnits, totalUnits,
            curriculumTerm, yearLevel, semester, defaultDifficulty,
            isMandatoryElective, electiveNotes, courseDescription
        ];

        const courseResult = await client.query(updateQuery, values);
        if (courseResult.rows.length === 0) {
            await client.query('ROLLBACK');
            return res.status(404).json({ error: 'Course not found' });
        }

        const realId = courseResult.rows[0].id;

        if (Array.isArray(prerequisites)) {
            await client.query('DELETE FROM prerequisites WHERE course_id = $1', [realId]);
            for (const pCode of prerequisites) {
                await client.query(
                    'INSERT INTO prerequisites (course_id, prerequisite_code) VALUES ($1, $2)',
                    [realId, pCode]
                );
            }
        }

        await client.query('COMMIT');
        res.json(courseResult.rows[0]);
    } catch (err) {
        await client.query('ROLLBACK');
        res.status(500).json({ error: err.message });
    } finally {
        client.release();
    }
});

app.delete('/api/courses/:id', requireAdmin, async (req, res) => {
    try {
        const { id } = req.params;
        const result = await db.query('DELETE FROM courses WHERE id = $1 OR code = $1 RETURNING *', [id]);
        if (result.rows.length === 0) {
            return res.status(404).json({ error: 'Course not found' });
        }
        res.json({ message: `Course ${id} deleted successfully` });
    } catch (err) {
        res.status(500).json({ error: err.message });
    }
});

// -----------------------------------------------------------------------------
// Authentication & Admin Portal Endpoints
// -----------------------------------------------------------------------------
function verifyAccountPassword(account, password) {
    if (!account.password_hash || !account.password_salt) {
        // Legacy fallback applies only to unhashed default student record, never to Admin accounts
        if ((account.role || 'STUDENT').toUpperCase() === 'ADMIN') {
            return false;
        }
        return password === 'Advisor2025!';
    }
    const salt = Buffer.from(account.password_salt, 'base64');
    const computed = hashPassword(password, salt);
    const compBuf = Buffer.from(computed);
    const hashBuf = Buffer.from(account.password_hash);
    if (compBuf.length !== hashBuf.length) return false;
    return crypto.timingSafeEqual(compBuf, hashBuf);
}

app.post('/api/auth/login', async (req, res) => {
    try {
        const { identifier, password } = req.body;
        if (!identifier || !password) {
            return res.status(400).json({ error: 'Student ID/Email and password are required.' });
        }

        const query = 'SELECT * FROM students WHERE LOWER(student_id) = LOWER($1) OR LOWER(email) = LOWER($1) LIMIT 1';
        const result = await db.query(query, [identifier.trim()]);
        if (result.rows.length === 0) {
            return res.status(404).json({ error: `No student record found for '${identifier}'.` });
        }

        const student = result.rows[0];
        if ((student.role || 'STUDENT').toUpperCase() === 'ADMIN') {
            return res.status(404).json({ error: `No student record found for '${identifier}'.` });
        }

        const isValid = verifyAccountPassword(student, password);
        if (!isValid) {
            return res.status(401).json({ error: 'Invalid password. Please verify your credentials and try again.' });
        }

        const token = issueSessionToken(student);
        const { password_hash, password_salt, ...safeStudent } = student;
        res.json({
            status: 'success',
            message: 'Authentication successful',
            token,
            role: safeStudent.role || 'STUDENT',
            student: safeStudent
        });
    } catch (err) {
        res.status(500).json({ error: err.message });
    }
});

app.post('/api/auth/admin/login', async (req, res) => {
    try {
        const { identifier, password } = req.body;
        if (!identifier || !password) {
            return res.status(400).json({ error: 'Administrator username/email and password are required.' });
        }

        const query = 'SELECT * FROM students WHERE LOWER(student_id) = LOWER($1) OR LOWER(email) = LOWER($1) LIMIT 1';
        const result = await db.query(query, [identifier.trim()]);
        if (result.rows.length === 0) {
            return res.status(401).json({ error: 'Invalid administrator credentials.' });
        }

        const account = result.rows[0];
        const isValid = verifyAccountPassword(account, password);
        if (!isValid) {
            return res.status(401).json({ error: 'Invalid administrator credentials.' });
        }

        const role = (account.role || 'STUDENT').toUpperCase();
        if (role !== 'ADMIN') {
            return res.status(403).json({
                error: 'Access denied. Only accounts with the Admin role can access the Admin Portal.'
            });
        }

        const token = issueSessionToken(account);
        const { password_hash, password_salt, ...safeAdmin } = account;
        res.json({
            status: 'success',
            message: 'Admin authentication successful',
            token,
            role: 'ADMIN',
            admin: safeAdmin
        });
    } catch (err) {
        res.status(500).json({ error: err.message });
    }
});

app.post('/api/auth/logout', authenticateToken, (req, res) => {
    if (req.sessionToken) {
        revokedTokens.add(req.sessionToken);
    }
    res.json({ status: 'success', message: 'Signed out successfully.' });
});

// Protect direct URL entry to /admin or /api/admin/* with strict backend RBAC
app.get(['/admin', '/admin/*', '/api/admin', '/api/admin/*'], requireAdmin, (req, res) => {
    res.json({
        status: 'success',
        message: 'Authorized Admin Portal session active',
        admin: req.user
    });
});

app.post('/api/auth/register', async (req, res) => {
    try {
        const { studentId, email, password, studentName, degreeProgram } = req.body;
        if (!studentId || !email || !password || !studentName) {
            return res.status(400).json({ error: 'All fields (Student ID, email, password, studentName) are required.' });
        }
        if (password.length < 6) {
            return res.status(400).json({ error: 'Password must be at least 6 characters.' });
        }
        if (studentId.trim().toLowerCase() === 'admin' || email.trim().toLowerCase() === 'admin@msunaawan.edu.ph') {
            return res.status(409).json({ error: 'A user with this ID or Email is already registered.' });
        }

        const existing = await db.query(
            'SELECT student_id FROM students WHERE LOWER(student_id) = LOWER($1) OR LOWER(email) = LOWER($2)',
            [studentId.trim(), email.trim()]
        );
        if (existing.rows.length > 0) {
            return res.status(409).json({ error: 'A student with this ID or Email is already registered.' });
        }

        const salt = crypto.randomBytes(16);
        const hash = hashPassword(password, salt);
        const saltB64 = salt.toString('base64');

        const insertQuery = `
            INSERT INTO students (student_id, email, password_hash, password_salt, student_name, degree_program, curriculum_version, role)
            VALUES ($1, $2, $3, $4, $5, $6, 'AY 2025-2026', 'STUDENT')
            RETURNING student_id, email, student_name, degree_program, curriculum_version, current_year_level, current_semester, confidence_level, role
        `;
        const result = await db.query(insertQuery, [
            studentId.trim(), email.trim(), hash, saltB64,
            studentName.trim(), (degreeProgram || 'Bachelor of Science in Fisheries').trim()
        ]);

        res.status(201).json({
            status: 'success',
            message: 'Account registered successfully',
            student: result.rows[0]
        });
    } catch (err) {
        res.status(500).json({ error: err.message });
    }
});

app.post('/api/auth/reset-password', async (req, res) => {
    try {
        const { identifier, newPassword } = req.body;
        if (!identifier || !newPassword) {
            return res.status(400).json({ error: 'Identifier and new password are required.' });
        }
        if (newPassword.length < 6) {
            return res.status(400).json({ error: 'New password must be at least 6 characters.' });
        }

        const studentRes = await db.query(
            'SELECT student_id, role FROM students WHERE LOWER(student_id) = LOWER($1) OR LOWER(email) = LOWER($1)',
            [identifier.trim()]
        );
        if (studentRes.rows.length === 0 || (studentRes.rows[0].role || 'STUDENT').toUpperCase() === 'ADMIN') {
            return res.status(404).json({ error: `No student account found for '${identifier}'.` });
        }

        const salt = crypto.randomBytes(16);
        const hash = hashPassword(newPassword, salt);
        const saltB64 = salt.toString('base64');

        await db.query(
            'UPDATE students SET password_hash = $1, password_salt = $2, updated_at = CURRENT_TIMESTAMP WHERE student_id = $3',
            [hash, saltB64, studentRes.rows[0].student_id]
        );

        res.json({ status: 'success', message: 'Password reset successfully.' });
    } catch (err) {
        res.status(500).json({ error: err.message });
    }
});

// -----------------------------------------------------------------------------
// 3. Student & Progress Endpoints
// -----------------------------------------------------------------------------
app.get('/api/students/:id', async (req, res) => {
    try {
        const { id } = req.params;
        const result = await db.query('SELECT * FROM students WHERE student_id = $1', [id]);
        if (result.rows.length === 0) {
            return res.status(404).json({ error: 'Student not found' });
        }
        res.json(result.rows[0]);
    } catch (err) {
        res.status(500).json({ error: err.message });
    }
});

app.put('/api/students/:id', async (req, res) => {
    try {
        const { id } = req.params;
        const { studentName, degreeProgram, curriculumVersion, currentYearLevel, currentSemester, confidenceLevel } = req.body;

        const query = `
            UPDATE students SET
                student_name = COALESCE($2, student_name),
                degree_program = COALESCE($3, degree_program),
                curriculum_version = COALESCE($4, curriculum_version),
                current_year_level = COALESCE($5, current_year_level),
                current_semester = COALESCE($6, current_semester),
                confidence_level = COALESCE($7, confidence_level),
                updated_at = CURRENT_TIMESTAMP
            WHERE student_id = $1
            RETURNING *
        `;
        const result = await db.query(query, [id, studentName, degreeProgram, curriculumVersion, currentYearLevel, currentSemester, confidenceLevel]);
        if (result.rows.length === 0) {
            return res.status(404).json({ error: 'Student not found' });
        }
        res.json(result.rows[0]);
    } catch (err) {
        res.status(500).json({ error: err.message });
    }
});

app.get('/api/students/:id/status', async (req, res) => {
    try {
        const { id } = req.params;
        const result = await db.query(
            'SELECT course_code, status, grade, completion_term FROM student_course_statuses WHERE student_id = $1',
            [id]
        );
        res.json(result.rows);
    } catch (err) {
        res.status(500).json({ error: err.message });
    }
});

app.post('/api/students/:id/status', async (req, res) => {
    try {
        const { id } = req.params;
        const { courseCode, status, grade, completionTerm } = req.body;

        const query = `
            INSERT INTO student_course_statuses (student_id, course_code, status, grade, completion_term, updated_at)
            VALUES ($1, $2, $3, $4, $5, CURRENT_TIMESTAMP)
            ON CONFLICT (student_id, course_code) DO UPDATE SET
                status = EXCLUDED.status,
                grade = COALESCE(EXCLUDED.grade, student_course_statuses.grade),
                completion_term = COALESCE(EXCLUDED.completion_term, student_course_statuses.completion_term),
                updated_at = CURRENT_TIMESTAMP
            RETURNING *
        `;
        const result = await db.query(query, [id, courseCode, status, grade || null, completionTerm || null]);
        res.json(result.rows[0]);
    } catch (err) {
        res.status(500).json({ error: err.message });
    }
});

// -----------------------------------------------------------------------------
// 4. Shared Plans Endpoints
// -----------------------------------------------------------------------------
app.get('/api/plans', async (req, res) => {
    try {
        const result = await db.query('SELECT * FROM shared_plans ORDER BY created_at DESC');
        res.json(result.rows);
    } catch (err) {
        res.status(500).json({ error: err.message });
    }
});

app.post('/api/plans', async (req, res) => {
    try {
        const { planId, studentName, degreeProgram, curriculumVersion, confidence, totalTerms, totalCredits, status, planJson } = req.body;
        const query = `
            INSERT INTO shared_plans (plan_id, student_name, degree_program, curriculum_version, confidence, total_terms, total_credits, status, plan_json, created_at)
            VALUES ($1, $2, $3, $4, $5, $6, $7, $8, $9, $10)
            ON CONFLICT (plan_id) DO UPDATE SET
                status = EXCLUDED.status,
                plan_json = EXCLUDED.plan_json
            RETURNING *
        `;
        const result = await db.query(query, [
            planId, studentName, degreeProgram, curriculumVersion,
            confidence || 7.0, totalTerms || 8, totalCredits || 0,
            status || 'DRAFT', JSON.stringify(planJson || {}), Date.now()
        ]);
        res.status(201).json(result.rows[0]);
    } catch (err) {
        res.status(500).json({ error: err.message });
    }
});

// -----------------------------------------------------------------------------
// 5. Cross-Platform Apple iOS / Google Android Calendar (.ics) Export Endpoint
// -----------------------------------------------------------------------------
app.get('/api/calendar/export.ics', (req, res) => {
    const studentName = (req.query.student || 'Student').toString().replace(/[\r\n]/g, '');
    const ics = [
        'BEGIN:VCALENDAR',
        'VERSION:2.0',
        'PRODID:-//CourseAdvisor//Academic Pathway Planner (Android & iOS)//EN',
        'CALSCALE:GREGORIAN',
        'METHOD:PUBLISH',
        `X-WR-CALNAME:CourseAdvisor - ${studentName}`,
        'BEGIN:VEVENT',
        'UID:study-session-1@courseadvisor.app',
        'DTSTAMP:20260901T000000Z',
        'DTSTART:20260907T180000',
        'DTEND:20260907T190000',
        'RRULE:FREQ=WEEKLY;BYDAY=MO,WE,FR;COUNT=18',
        'SUMMARY:CourseAdvisor Study Session',
        'DESCRIPTION:Weekly academic review block synced for Android & iOS',
        'BEGIN:VALARM',
        'TRIGGER:-PT30M',
        'ACTION:DISPLAY',
        'DESCRIPTION:Upcoming CourseAdvisor Study Session',
        'END:VALARM',
        'END:VEVENT',
        'END:VCALENDAR'
    ].join('\r\n');
    res.setHeader('Content-Type', 'text/calendar; charset=utf-8');
    res.setHeader('Content-Disposition', 'attachment; filename="courseadvisor_schedule.ics"');
    res.send(ics);
});

// Start server
app.listen(PORT, () => {
    console.log(`CourseAdvisor Backend running on http://localhost:${PORT}`);
    console.log(`PostgreSQL connected to database: ${process.env.PGDATABASE || 'course_advisor'}`);
});
