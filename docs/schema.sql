-- ============================================================================
-- AdaptaCode - Esquema de Base de Datos (MySQL 8.0+)
-- Diseño relacional multi-curso con soporte para motor adaptativo,
-- analítica docente y tutor híbrido (reglas + LLM).
-- ============================================================================

CREATE DATABASE IF NOT EXISTS adaptacode
  CHARACTER SET utf8mb4
  COLLATE utf8mb4_unicode_ci;

USE adaptacode;

-- ----------------------------------------------------------------------------
-- 1. Usuarios y seguridad
-- ----------------------------------------------------------------------------
CREATE TABLE users (
  id                 BIGINT UNSIGNED AUTO_INCREMENT PRIMARY KEY,
  email              VARCHAR(190) NOT NULL,
  password_hash      VARCHAR(255) NOT NULL,
  full_name          VARCHAR(150) NOT NULL,
  role               ENUM('STUDENT', 'TEACHER', 'ADMIN') NOT NULL DEFAULT 'STUDENT',
  xp                 INT UNSIGNED NOT NULL DEFAULT 0,
  current_streak     INT UNSIGNED NOT NULL DEFAULT 0,
  last_activity_date DATE NULL,
  timezone           VARCHAR(64) NOT NULL DEFAULT 'America/Mexico_City',
  is_active          BOOLEAN NOT NULL DEFAULT TRUE,
  created_at         DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP,
  updated_at         DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
  CONSTRAINT uq_users_email UNIQUE (email)
) ENGINE=InnoDB;

CREATE TABLE teacher_invites (
  id          BIGINT UNSIGNED AUTO_INCREMENT PRIMARY KEY,
  code        VARCHAR(64) NOT NULL,
  created_by  BIGINT UNSIGNED NULL,
  used_by     BIGINT UNSIGNED NULL,
  expires_at  DATETIME NOT NULL,
  used_at     DATETIME NULL,
  created_at  DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP,
  CONSTRAINT uq_teacher_invites_code UNIQUE (code),
  CONSTRAINT fk_invites_created_by FOREIGN KEY (created_by) REFERENCES users(id) ON DELETE SET NULL,
  CONSTRAINT fk_invites_used_by FOREIGN KEY (used_by) REFERENCES users(id) ON DELETE SET NULL
) ENGINE=InnoDB;

CREATE TABLE password_reset_tokens (
  id          BIGINT UNSIGNED AUTO_INCREMENT PRIMARY KEY,
  user_id     BIGINT UNSIGNED NOT NULL,
  token_hash  VARCHAR(255) NOT NULL,
  expires_at  DATETIME NOT NULL,
  used_at     DATETIME NULL,
  created_at  DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP,
  CONSTRAINT uq_reset_token_hash UNIQUE (token_hash),
  CONSTRAINT fk_reset_user FOREIGN KEY (user_id) REFERENCES users(id) ON DELETE CASCADE,
  INDEX idx_reset_user_expires (user_id, expires_at)
) ENGINE=InnoDB;

-- ----------------------------------------------------------------------------
-- 2. Cursos, grupos e inscripciones
-- ----------------------------------------------------------------------------
CREATE TABLE courses (
  id                   BIGINT UNSIGNED AUTO_INCREMENT PRIMARY KEY,
  slug                 VARCHAR(80) NOT NULL,
  title                VARCHAR(150) NOT NULL,
  description          TEXT NULL,
  language             ENUM('JAVASCRIPT') NOT NULL DEFAULT 'JAVASCRIPT',
  teacher_id           BIGINT UNSIGNED NOT NULL,
  join_code            VARCHAR(16) NOT NULL,
  adaptive_config_json JSON NOT NULL,
  is_active            BOOLEAN NOT NULL DEFAULT TRUE,
  created_at           DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP,
  updated_at           DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
  CONSTRAINT uq_courses_slug UNIQUE (slug),
  CONSTRAINT uq_courses_join_code UNIQUE (join_code),
  CONSTRAINT fk_courses_teacher FOREIGN KEY (teacher_id) REFERENCES users(id) ON DELETE RESTRICT,
  INDEX idx_courses_teacher (teacher_id)
) ENGINE=InnoDB;

CREATE TABLE enrollments (
  id          BIGINT UNSIGNED AUTO_INCREMENT PRIMARY KEY,
  course_id   BIGINT UNSIGNED NOT NULL,
  student_id  BIGINT UNSIGNED NOT NULL,
  status      ENUM('ACTIVE', 'DROPPED') NOT NULL DEFAULT 'ACTIVE',
  enrolled_at DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP,
  CONSTRAINT uq_enrollment_course_student UNIQUE (course_id, student_id),
  CONSTRAINT fk_enroll_course FOREIGN KEY (course_id) REFERENCES courses(id) ON DELETE CASCADE,
  CONSTRAINT fk_enroll_student FOREIGN KEY (student_id) REFERENCES users(id) ON DELETE CASCADE,
  INDEX idx_enroll_student (student_id)
) ENGINE=InnoDB;

-- ----------------------------------------------------------------------------
-- 3. Currículo: temas y ejercicios
-- ----------------------------------------------------------------------------
CREATE TABLE topics (
  id          BIGINT UNSIGNED AUTO_INCREMENT PRIMARY KEY,
  course_id   BIGINT UNSIGNED NOT NULL,
  slug        VARCHAR(50) NOT NULL,
  title       VARCHAR(120) NOT NULL,
  short_title VARCHAR(50) NOT NULL,
  order_index INT UNSIGNED NOT NULL,
  created_at  DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP,
  CONSTRAINT uq_topic_course_slug UNIQUE (course_id, slug),
  CONSTRAINT uq_topic_course_order UNIQUE (course_id, order_index),
  CONSTRAINT fk_topics_course FOREIGN KEY (course_id) REFERENCES courses(id) ON DELETE CASCADE
) ENGINE=InnoDB;

CREATE TABLE exercises (
  id           BIGINT UNSIGNED AUTO_INCREMENT PRIMARY KEY,
  topic_id     BIGINT UNSIGNED NOT NULL,
  slug         VARCHAR(50) NOT NULL,
  title        VARCHAR(150) NOT NULL,
  difficulty   INT UNSIGNED NOT NULL CHECK (difficulty BETWEEN 1 AND 3),
  fn_name      VARCHAR(80) NOT NULL,
  prompt       TEXT NOT NULL,
  starter_code TEXT NOT NULL,
  cases_json   JSON NOT NULL,
  hints_json   JSON NOT NULL,
  order_index  INT UNSIGNED NOT NULL,
  is_active    BOOLEAN NOT NULL DEFAULT TRUE,
  created_at   DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP,
  updated_at   DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
  CONSTRAINT uq_exercise_topic_slug UNIQUE (topic_id, slug),
  CONSTRAINT fk_exercises_topic FOREIGN KEY (topic_id) REFERENCES topics(id) ON DELETE CASCADE,
  INDEX idx_exercises_topic_order (topic_id, order_index)
) ENGINE=InnoDB;

-- ----------------------------------------------------------------------------
-- 4. Progreso por ejercicio e historial de intentos
-- ----------------------------------------------------------------------------
CREATE TABLE student_exercise_progress (
  id              BIGINT UNSIGNED AUTO_INCREMENT PRIMARY KEY,
  student_id      BIGINT UNSIGNED NOT NULL,
  exercise_id     BIGINT UNSIGNED NOT NULL,
  draft_code      MEDIUMTEXT NULL,
  hints_used      INT UNSIGNED NOT NULL DEFAULT 0,
  attempts_count  INT UNSIGNED NOT NULL DEFAULT 0,
  is_solved       BOOLEAN NOT NULL DEFAULT FALSE,
  first_solved_at DATETIME NULL,
  best_xp_awarded INT UNSIGNED NOT NULL DEFAULT 0,
  updated_at      DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
  CONSTRAINT uq_progress_student_exercise UNIQUE (student_id, exercise_id),
  CONSTRAINT fk_progress_student FOREIGN KEY (student_id) REFERENCES users(id) ON DELETE CASCADE,
  CONSTRAINT fk_progress_exercise FOREIGN KEY (exercise_id) REFERENCES exercises(id) ON DELETE CASCADE,
  INDEX idx_progress_student_solved (student_id, is_solved)
) ENGINE=InnoDB;

CREATE TABLE attempts (
  id                BIGINT UNSIGNED AUTO_INCREMENT PRIMARY KEY,
  student_id        BIGINT UNSIGNED NOT NULL,
  course_id         BIGINT UNSIGNED NOT NULL,
  exercise_id       BIGINT UNSIGNED NOT NULL,
  submitted_code    MEDIUMTEXT NOT NULL,
  passed            BOOLEAN NOT NULL,
  passed_cases      INT UNSIGNED NOT NULL,
  total_cases       INT UNSIGNED NOT NULL,
  error_category    VARCHAR(50) NULL,
  execution_ms      INT UNSIGNED NULL,
  test_results_json JSON NULL,
  xp_awarded        INT UNSIGNED NOT NULL DEFAULT 0,
  created_at        DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP,
  CONSTRAINT fk_attempts_student FOREIGN KEY (student_id) REFERENCES users(id) ON DELETE CASCADE,
  CONSTRAINT fk_attempts_course FOREIGN KEY (course_id) REFERENCES courses(id) ON DELETE CASCADE,
  CONSTRAINT fk_attempts_exercise FOREIGN KEY (exercise_id) REFERENCES exercises(id) ON DELETE CASCADE,
  INDEX idx_attempts_student_course_time (student_id, course_id, created_at DESC),
  INDEX idx_attempts_student_ex_time (student_id, exercise_id, created_at DESC),
  INDEX idx_attempts_course_time (course_id, created_at DESC)
) ENGINE=InnoDB;

-- ----------------------------------------------------------------------------
-- 5. Conversaciones del Tutor Híbrido
-- ----------------------------------------------------------------------------
CREATE TABLE tutor_messages (
  id          BIGINT UNSIGNED AUTO_INCREMENT PRIMARY KEY,
  student_id  BIGINT UNSIGNED NOT NULL,
  exercise_id BIGINT UNSIGNED NOT NULL,
  sender      ENUM('USER', 'TUTOR') NOT NULL,
  source      ENUM('RULES', 'LLM', 'HINT', 'USER_INPUT') NOT NULL,
  message     TEXT NOT NULL,
  hint_level  INT UNSIGNED NULL,
  created_at  DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP,
  CONSTRAINT fk_tutor_student FOREIGN KEY (student_id) REFERENCES users(id) ON DELETE CASCADE,
  CONSTRAINT fk_tutor_exercise FOREIGN KEY (exercise_id) REFERENCES exercises(id) ON DELETE CASCADE,
  INDEX idx_tutor_student_ex_time (student_id, exercise_id, created_at)
) ENGINE=InnoDB;
