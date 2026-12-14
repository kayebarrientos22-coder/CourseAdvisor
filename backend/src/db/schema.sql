-- =============================================================================
-- CourseAdvisor Database Schema for PostgreSQL
-- Database: course_advisor
-- =============================================================================

CREATE TABLE IF NOT EXISTS curriculums (
    curriculum_id VARCHAR(50) PRIMARY KEY,
    degree_program VARCHAR(255) NOT NULL,
    institution VARCHAR(255) NOT NULL,
    effective_ay VARCHAR(50) NOT NULL,
    total_units INT NOT NULL,
    created_at TIMESTAMP WITH TIME ZONE DEFAULT CURRENT_TIMESTAMP
);

CREATE TABLE IF NOT EXISTS courses (
    id VARCHAR(50) PRIMARY KEY,
    code VARCHAR(50) NOT NULL UNIQUE,
    title VARCHAR(255) NOT NULL,
    lecture_units INT NOT NULL DEFAULT 0,
    lab_units INT NOT NULL DEFAULT 0,
    total_units INT NOT NULL DEFAULT 0,
    curriculum_term VARCHAR(50) NOT NULL,
    year_level INT NOT NULL,
    semester INT NOT NULL,
    default_difficulty NUMERIC(3, 1) NOT NULL DEFAULT 5.0,
    is_mandatory_elective BOOLEAN NOT NULL DEFAULT FALSE,
    elective_notes TEXT,
    course_description TEXT,
    created_at TIMESTAMP WITH TIME ZONE DEFAULT CURRENT_TIMESTAMP
);

CREATE TABLE IF NOT EXISTS prerequisites (
    id SERIAL PRIMARY KEY,
    course_id VARCHAR(50) NOT NULL REFERENCES courses(id) ON DELETE CASCADE,
    prerequisite_code VARCHAR(50) NOT NULL
);

CREATE TABLE IF NOT EXISTS students (
    student_id VARCHAR(50) PRIMARY KEY,
    email VARCHAR(255) UNIQUE NOT NULL DEFAULT 'scholar@msunaawan.edu.ph',
    password_hash VARCHAR(255),
    password_salt VARCHAR(255),
    student_name VARCHAR(255) NOT NULL,
    degree_program VARCHAR(255) NOT NULL,
    curriculum_version VARCHAR(50) NOT NULL,
    current_year_level INT NOT NULL DEFAULT 1,
    current_semester VARCHAR(50) NOT NULL DEFAULT '1st Semester',
    confidence_level NUMERIC(3, 1) NOT NULL DEFAULT 7.0,
    role VARCHAR(50) NOT NULL DEFAULT 'STUDENT',
    created_at TIMESTAMP WITH TIME ZONE DEFAULT CURRENT_TIMESTAMP,
    updated_at TIMESTAMP WITH TIME ZONE DEFAULT CURRENT_TIMESTAMP
);

CREATE TABLE IF NOT EXISTS student_course_statuses (
    id SERIAL PRIMARY KEY,
    student_id VARCHAR(50) NOT NULL REFERENCES students(student_id) ON DELETE CASCADE,
    course_code VARCHAR(50) NOT NULL,
    status VARCHAR(50) NOT NULL,
    grade VARCHAR(20),
    completion_term VARCHAR(50),
    updated_at TIMESTAMP WITH TIME ZONE DEFAULT CURRENT_TIMESTAMP,
    UNIQUE(student_id, course_code)
);

CREATE TABLE IF NOT EXISTS course_difficulties (
    course_code VARCHAR(50) PRIMARY KEY,
    difficulty_rating NUMERIC(3, 1) NOT NULL,
    rating_source VARCHAR(50) NOT NULL DEFAULT 'USER_RATED',
    updated_at TIMESTAMP WITH TIME ZONE DEFAULT CURRENT_TIMESTAMP
);

CREATE TABLE IF NOT EXISTS shared_plans (
    plan_id VARCHAR(100) PRIMARY KEY,
    student_name VARCHAR(255) NOT NULL,
    degree_program VARCHAR(255) NOT NULL,
    curriculum_version VARCHAR(50) NOT NULL,
    confidence NUMERIC(3, 1) NOT NULL,
    total_terms INT NOT NULL,
    total_credits INT NOT NULL,
    status VARCHAR(50) NOT NULL DEFAULT 'DRAFT',
    plan_json JSONB NOT NULL,
    created_at BIGINT NOT NULL
);

-- Indexes for optimal lookup performance
CREATE INDEX IF NOT EXISTS idx_courses_code ON courses(code);
CREATE INDEX IF NOT EXISTS idx_prereq_course_id ON prerequisites(course_id);
CREATE INDEX IF NOT EXISTS idx_prereq_code ON prerequisites(prerequisite_code);
CREATE INDEX IF NOT EXISTS idx_status_student_id ON student_course_statuses(student_id);
CREATE INDEX IF NOT EXISTS idx_students_email ON students(email);
