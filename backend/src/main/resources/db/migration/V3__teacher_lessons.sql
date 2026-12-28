-- Lecciones creadas por docentes. course_id NULL = lección base de la plataforma.
ALTER TABLE lessons
  ADD COLUMN course_id BIGINT UNSIGNED NULL,
  ADD CONSTRAINT fk_lessons_course FOREIGN KEY (course_id) REFERENCES courses(id) ON DELETE CASCADE;
