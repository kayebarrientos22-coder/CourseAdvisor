const fs = require('fs');
const path = require('path');

const jsonPath = path.resolve(__dirname, '../../../app/src/main/assets/curriculum_msu_naawan_bs_fisheries.json');
const curriculum = JSON.parse(fs.readFileSync(jsonPath, 'utf8'));

function escapeSql(str) {
    if (str === null || str === undefined) return 'NULL';
    return "'" + str.replace(/'/g, "''") + "'";
}

function parseTerm(termStr) {
    // e.g. YEAR1_SEM1 -> year: 1, sem: 1
    const match = termStr.match(/YEAR(\d+)_SEM(\d+)/i);
    if (match) {
        return { year: parseInt(match[1]), sem: parseInt(match[2]) };
    }
    return { year: 1, sem: 1 };
}

let sql = `-- =============================================================================\n`;
sql += `-- CourseAdvisor Database Seed Data\n`;
sql += `-- Curriculum: ${curriculum.degreeProgram} (${curriculum.institution})\n`;
sql += `-- =============================================================================\n\n`;

// 1. Insert Curriculum
sql += `INSERT INTO curriculums (curriculum_id, degree_program, institution, effective_ay, total_units)\n`;
sql += `VALUES ('curr_bs_fisheries_2025', ${escapeSql(curriculum.degreeProgram)}, ${escapeSql(curriculum.institution)}, ${escapeSql(curriculum.effectiveAY)}, ${curriculum.totalUnits})\n`;
sql += `ON CONFLICT (curriculum_id) DO UPDATE SET\n`;
sql += `  degree_program = EXCLUDED.degree_program,\n`;
sql += `  effective_ay = EXCLUDED.effective_ay,\n`;
sql += `  total_units = EXCLUDED.total_units;\n\n`;

// 2. Insert Default Student & Admin Accounts
sql += `INSERT INTO students (student_id, email, student_name, degree_program, curriculum_version, current_year_level, current_semester, confidence_level, role)\n`;
sql += `VALUES ('student_default', 'scholar@msunaawan.edu.ph', 'Fisheries Scholar', ${escapeSql(curriculum.degreeProgram)}, ${escapeSql(curriculum.effectiveAY)}, 1, '1st Semester', 7.0, 'STUDENT')\n`;
sql += `ON CONFLICT (student_id) DO NOTHING;\n\n`;

sql += `INSERT INTO students (student_id, email, password_hash, password_salt, student_name, degree_program, curriculum_version, current_year_level, current_semester, confidence_level, role)\n`;
sql += `VALUES ('admin', 'admin@msunaawan.edu.ph', '3idZtdz5XOT3rgyMuvq6pnElBtG/KtsXAJkCNFYkVNw=', 'c2VjdXJlYWRtaW5zYWx0MQ==', 'Curriculum Administrator', ${escapeSql(curriculum.degreeProgram)}, ${escapeSql(curriculum.effectiveAY)}, 1, '1st Semester', 7.0, 'ADMIN')\n`;
sql += `ON CONFLICT (student_id) DO UPDATE SET role = 'ADMIN', password_hash = EXCLUDED.password_hash, password_salt = EXCLUDED.password_salt;\n\n`;

// 3. Clear existing courses and prerequisites for clean reload
sql += `DELETE FROM prerequisites;\n`;
sql += `DELETE FROM courses;\n\n`;

// 4. Insert Courses
sql += `INSERT INTO courses (id, code, title, lecture_units, lab_units, total_units, curriculum_term, year_level, semester, default_difficulty, is_mandatory_elective, elective_notes, course_description)\nVALUES\n`;

const courseValues = curriculum.courses.map(c => {
    const term = parseTerm(c.curriculumTerm || 'YEAR1_SEM1');
    const isElective = c.isMandatoryElective ? 'TRUE' : 'FALSE';
    return `(${escapeSql(c.id)}, ${escapeSql(c.code)}, ${escapeSql(c.title)}, ${c.lectureUnits || 0}, ${c.labUnits || 0}, ${c.totalUnits || 0}, ${escapeSql(c.curriculumTerm)}, ${term.year}, ${term.sem}, ${c.defaultDifficulty || 5.0}, ${isElective}, ${escapeSql(c.electiveNotes)}, ${escapeSql(c.courseDescription)})`;
});

sql += courseValues.join(',\n') + ';\n\n';

// 5. Insert Prerequisites
const prereqRows = [];
curriculum.courses.forEach(c => {
    if (Array.isArray(c.prerequisites) && c.prerequisites.length > 0) {
        c.prerequisites.forEach(pCode => {
            prereqRows.push(`(${escapeSql(c.id)}, ${escapeSql(pCode)})`);
        });
    }
});

if (prereqRows.length > 0) {
    sql += `INSERT INTO prerequisites (course_id, prerequisite_code)\nVALUES\n`;
    sql += prereqRows.join(',\n') + ';\n';
}

const outPath = path.resolve(__dirname, 'seed.sql');
fs.writeFileSync(outPath, sql, 'utf8');
console.log(`Generated seed.sql successfully with ${curriculum.courses.length} courses and ${prereqRows.length} prerequisites!`);
