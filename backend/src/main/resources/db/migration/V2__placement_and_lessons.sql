-- Flyway V2: Prueba de nivel, nivel en cursos y lecciones estilo Duolingo

ALTER TABLE courses
  ADD COLUMN level ENUM('LOW', 'MEDIUM', 'HIGH') NOT NULL DEFAULT 'LOW' AFTER language;

CREATE TABLE placement_questions (
  id              BIGINT UNSIGNED AUTO_INCREMENT PRIMARY KEY,
  difficulty      ENUM('EASY', 'MEDIUM', 'HARD') NOT NULL,
  prompt          TEXT NOT NULL,
  code_snippet    TEXT NULL,
  options_json    JSON NOT NULL,
  correct_option  VARCHAR(255) NOT NULL,
  order_index     INT UNSIGNED NOT NULL,
  is_active       BOOLEAN NOT NULL DEFAULT TRUE,
  created_at      DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP,
  CONSTRAINT uq_placement_q_order UNIQUE (order_index)
) ENGINE=InnoDB;

CREATE TABLE placement_results (
  id              BIGINT UNSIGNED AUTO_INCREMENT PRIMARY KEY,
  student_id      BIGINT UNSIGNED NOT NULL,
  score           INT UNSIGNED NOT NULL,
  total_questions INT UNSIGNED NOT NULL,
  level           ENUM('LOW', 'MEDIUM', 'HIGH') NOT NULL,
  answers_json    JSON NOT NULL,
  completed_at    DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP,
  CONSTRAINT uq_placement_student UNIQUE (student_id),
  CONSTRAINT fk_placement_student FOREIGN KEY (student_id) REFERENCES users(id) ON DELETE CASCADE
) ENGINE=InnoDB;

CREATE TABLE lessons (
  id          BIGINT UNSIGNED AUTO_INCREMENT PRIMARY KEY,
  slug        VARCHAR(50) NOT NULL,
  title       VARCHAR(120) NOT NULL,
  description VARCHAR(255) NOT NULL,
  order_index INT UNSIGNED NOT NULL,
  xp_reward   INT UNSIGNED NOT NULL DEFAULT 30,
  is_active   BOOLEAN NOT NULL DEFAULT TRUE,
  created_at  DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP,
  CONSTRAINT uq_lessons_slug UNIQUE (slug),
  CONSTRAINT uq_lessons_order UNIQUE (order_index)
) ENGINE=InnoDB;

CREATE TABLE lesson_questions (
  id                  BIGINT UNSIGNED AUTO_INCREMENT PRIMARY KEY,
  lesson_id           BIGINT UNSIGNED NOT NULL,
  question_type       ENUM('MULTIPLE_CHOICE', 'FILL_BLANK', 'ORDER_LINES') NOT NULL,
  prompt              TEXT NOT NULL,
  code_snippet        TEXT NULL,
  options_json        JSON NOT NULL,
  correct_answer_json JSON NOT NULL,
  explanation         TEXT NOT NULL,
  order_index         INT UNSIGNED NOT NULL,
  CONSTRAINT uq_lesson_q_order UNIQUE (lesson_id, order_index),
  CONSTRAINT fk_lesson_q_lesson FOREIGN KEY (lesson_id) REFERENCES lessons(id) ON DELETE CASCADE
) ENGINE=InnoDB;

CREATE TABLE lesson_attempts (
  id              BIGINT UNSIGNED AUTO_INCREMENT PRIMARY KEY,
  student_id      BIGINT UNSIGNED NOT NULL,
  lesson_id       BIGINT UNSIGNED NOT NULL,
  lives_remaining INT UNSIGNED NOT NULL DEFAULT 3,
  current_index   INT UNSIGNED NOT NULL DEFAULT 0,
  correct_count   INT UNSIGNED NOT NULL DEFAULT 0,
  status          ENUM('IN_PROGRESS', 'COMPLETED', 'FAILED') NOT NULL DEFAULT 'IN_PROGRESS',
  xp_awarded      INT UNSIGNED NOT NULL DEFAULT 0,
  started_at      DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP,
  finished_at     DATETIME NULL,
  CONSTRAINT fk_lesson_att_student FOREIGN KEY (student_id) REFERENCES users(id) ON DELETE CASCADE,
  CONSTRAINT fk_lesson_att_lesson FOREIGN KEY (lesson_id) REFERENCES lessons(id) ON DELETE CASCADE,
  INDEX idx_lesson_att_student_lesson (student_id, lesson_id, started_at DESC)
) ENGINE=InnoDB;

CREATE TABLE lesson_completions (
  id           BIGINT UNSIGNED AUTO_INCREMENT PRIMARY KEY,
  student_id   BIGINT UNSIGNED NOT NULL,
  lesson_id    BIGINT UNSIGNED NOT NULL,
  xp_awarded   INT UNSIGNED NOT NULL DEFAULT 0,
  completed_at DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP,
  CONSTRAINT uq_lesson_completion_student UNIQUE (student_id, lesson_id),
  CONSTRAINT fk_lesson_comp_student FOREIGN KEY (student_id) REFERENCES users(id) ON DELETE CASCADE,
  CONSTRAINT fk_lesson_comp_lesson FOREIGN KEY (lesson_id) REFERENCES lessons(id) ON DELETE CASCADE
) ENGINE=InnoDB;

-- ============================================================
-- Semilla: 10 preguntas de prueba de nivel (4 fáciles, 3 medias, 3 difíciles)
-- La calificación se hace por texto exacto (correct_option), nunca por posición.
-- ============================================================
INSERT INTO placement_questions (difficulty, prompt, code_snippet, options_json, correct_option, order_index) VALUES
('EASY',
 '¿Qué imprime el siguiente código?',
 'let x = 5;\nx = x + 3;\nconsole.log(x);',
 '["5", "8", "53", "Error"]',
 '8', 1),

('EASY',
 '¿Qué tipo de dato representa "hola" en JavaScript?',
 NULL,
 '["number", "boolean", "string", "array"]',
 'string', 2),

('EASY',
 '¿Qué imprime este código?',
 'const edad = 15;\nif (edad >= 18) {\n  console.log("Mayor");\n} else {\n  console.log("Menor");\n}',
 '["Mayor", "Menor", "true", "No imprime nada"]',
 'Menor', 3),

('EASY',
 'En const frutas = ["manzana", "pera", "uva"];, ¿qué valor tiene frutas[1]?',
 NULL,
 '["\\"manzana\\"", "\\"pera\\"", "\\"uva\\"", "undefined"]',
 '"pera"', 4),

('MEDIUM',
 '¿Qué resultado da 2 + 3 * 4 === 14?',
 NULL,
 '["true", "false", "20", "14"]',
 'true', 5),

('MEDIUM',
 '¿Cuántas veces se imprime "JS"?',
 'let i = 0;\nwhile (i < 3) {\n  console.log("JS");\n  i++;\n}',
 '["2", "3", "4", "Infinitas veces"]',
 '3', 6),

('MEDIUM',
 '¿Qué valor tiene suma al terminar el ciclo?',
 'let suma = 0;\nfor (let i = 1; i <= 4; i++) {\n  suma += i;\n}',
 '["6", "10", "4", "9"]',
 '10', 7),

('HARD',
 '¿Qué imprime este código?',
 'function doble(n) {\n  n * 2;\n}\nconsole.log(doble(5));',
 '["10", "5", "undefined", "NaN"]',
 'undefined', 8),

('HARD',
 '¿Qué valor imprime al final?',
 'const nums = [2, 5, 1, 8, 3];\nlet m = nums[0];\nfor (let i = 1; i < nums.length; i++) {\n  if (nums[i] > m) m = nums[i];\n}\nconsole.log(m);',
 '["2", "5", "8", "19"]',
 '8', 9),

('HARD',
 '¿Qué regresa calc(6)?',
 'function calc(n) {\n  let r = 0;\n  for (let i = 1; i <= n; i++) {\n    if (i % 2 === 0) r += i;\n  }\n  return r;\n}',
 '["6", "9", "12", "21"]',
 '12', 10);

-- ============================================================
-- Semilla: 6 lecciones en orden (Variables, Condicionales, Ciclos while, Ciclos for, Arreglos, Funciones)
-- ============================================================
INSERT INTO lessons (slug, title, description, order_index, xp_reward) VALUES
('var',   'Variables',      'Declaración de variables, tipos básicos y operadores.', 1, 30),
('if',    'Condicionales',  'Comparaciones estrictas, if/else y operadores lógicos.', 2, 30),
('while', 'Ciclos while',   'Repetición por condición, contadores y ciclos infinitos.', 3, 30),
('for',   'Ciclos for',     'Conteos, acumuladores, break e incrementos personalizados.', 4, 30),
('arr',   'Arreglos',       'Índices, length, push, pop y acceso al último elemento.', 5, 30),
('fn',    'Funciones',      'Parámetros, return y llamadas a funciones.', 6, 30);

-- Lección 1: Variables
INSERT INTO lesson_questions (lesson_id, question_type, prompt, code_snippet, options_json, correct_answer_json, explanation, order_index)
SELECT l.id, q.question_type, q.prompt, q.code_snippet, q.options_json, q.correct_answer_json, q.explanation, q.order_index
FROM lessons l
JOIN (
  SELECT 'MULTIPLE_CHOICE' AS question_type,
         '¿Cuál palabra clave declara una variable que no se va a reasignar?' AS prompt,
         NULL AS code_snippet,
         '["let", "const", "var", "static"]' AS options_json,
         '{"accepted":["const"],"display":"const"}' AS correct_answer_json,
         'const declara una constante cuya referencia no puede reasignarse.' AS explanation,
         1 AS order_index
  UNION ALL
  SELECT 'FILL_BLANK',
         'Declara con sintaxis moderna una variable llamada edad que podrá cambiar después.',
         '___ edad = 20;',
         '["let", "const", "function", "return"]',
         '{"accepted":["let"],"display":"let"}',
         'Usa let cuando necesites cambiar el valor de la variable más adelante.',
         2
  UNION ALL
  SELECT 'ORDER_LINES',
         'Ordena las líneas para declarar precio en 100, sumarle 20 y mostrar el resultado (120).',
         NULL,
         '["console.log(precio);", "let precio = 100;", "precio = precio + 20;"]',
         '{"lines":["let precio = 100;","precio = precio + 20;","console.log(precio);"],"display":"let precio = 100;\\nprecio = precio + 20;\\nconsole.log(precio);"}',
         'Primero se declara precio, luego se actualiza su valor y al final se imprime.',
         3
  UNION ALL
  SELECT 'MULTIPLE_CHOICE',
         '¿Qué valor guarda total después de ejecutar este código?',
         'const a = "5";\nconst b = 2;\nconst total = a + b;',
         '["7", "\\"52\\"", "\\"7\\"", "NaN"]',
         '{"accepted":["\\"52\\""],"display":"\\"52\\""}',
         'Al sumar un texto ("5") con un número (2), JavaScript concatena y produce "52".',
         4
  UNION ALL
  SELECT 'FILL_BLANK',
         'Obtén el residuo de dividir 10 entre 3 (resultado: 1).',
         'const residuo = 10 ___ 3;',
         '["%", "/", "*", "//"]',
         '{"accepted":["%"],"display":"%"}',
         'El operador % (módulo) devuelve lo que sobra en una división entera.',
         5
) q
WHERE l.slug = 'var';

-- Lección 2: Condicionales
INSERT INTO lesson_questions (lesson_id, question_type, prompt, code_snippet, options_json, correct_answer_json, explanation, order_index)
SELECT l.id, q.question_type, q.prompt, q.code_snippet, q.options_json, q.correct_answer_json, q.explanation, q.order_index
FROM lessons l
JOIN (
  SELECT 'MULTIPLE_CHOICE' AS question_type,
         '¿Qué operador compara valor y tipo de forma estricta?' AS prompt,
         NULL AS code_snippet,
         '["=", "==", "===", "!="]' AS options_json,
         '{"accepted":["==="],"display":"==="}' AS correct_answer_json,
         '=== verifica que ambos lados tengan el mismo valor y el mismo tipo de dato.' AS explanation,
         1 AS order_index
  UNION ALL
  SELECT 'FILL_BLANK',
         'Entra al if solo cuando nota sea mayor o igual a 6.',
         'if (nota ___ 6) { console.log("Aprobado"); }',
         '[">=", ">", "<=", "=="]',
         '{"accepted":[">="],"display":">="}',
         '>= incluye el 6 y cualquier número mayor.',
         2
  UNION ALL
  SELECT 'ORDER_LINES',
         'Ordena las líneas para verificar si n es positivo e imprimir "Positivo" o "No positivo".',
         NULL,
         '["} else {", "  console.log(\\"No positivo\\");", "if (n > 0) {", "}", "  console.log(\\"Positivo\\");"]',
         '{"lines":["if (n > 0) {","  console.log(\\"Positivo\\");","} else {","  console.log(\\"No positivo\\");","}"],"display":"if (n > 0) {\\n  console.log(\\"Positivo\\");\\n} else {\\n  console.log(\\"No positivo\\");\\n}"}',
         'El bloque if se ejecuta si n > 0 es verdadero; si no, entra al else.',
         3
  UNION ALL
  SELECT 'MULTIPLE_CHOICE',
         '¿Qué imprime este código?',
         'const x = 10;\nif (x > 5 && x < 8) {\n  console.log("A");\n} else {\n  console.log("B");\n}',
         '["\\"A\\"", "\\"B\\"", "\\"AB\\"", "No imprime nada"]',
         '{"accepted":["\\"B\\""],"display":"\\"B\\""}',
         'Con && ambas condiciones deben cumplirse; 10 < 8 es falso, así que entra al else.',
         4
  UNION ALL
  SELECT 'FILL_BLANK',
         'La condición se cumple si esAdmin o esDocente es verdadero.',
         'if (esAdmin ___ esDocente) { permitir(); }',
         '["||", "&&", "===", "!"]',
         '{"accepted":["||"],"display":"||"}',
         '|| (OR) es verdadero si al menos una de las condiciones se cumple.',
         5
) q
WHERE l.slug = 'if';

-- Lección 3: Ciclos while
INSERT INTO lesson_questions (lesson_id, question_type, prompt, code_snippet, options_json, correct_answer_json, explanation, order_index)
SELECT l.id, q.question_type, q.prompt, q.code_snippet, q.options_json, q.correct_answer_json, q.explanation, q.order_index
FROM lessons l
JOIN (
  SELECT 'MULTIPLE_CHOICE' AS question_type,
         '¿Cuándo deja de ejecutarse un ciclo while (condición)?' AS prompt,
         NULL AS code_snippet,
         '["Después de 10 vueltas", "Cuando la condición es false", "Cuando la condición es true", "Al final del archivo"]' AS options_json,
         '{"accepted":["Cuando la condición es false"],"display":"Cuando la condición es false"}' AS correct_answer_json,
         'El while repite su bloque mientras la condición sea true y se detiene al volverse false.' AS explanation,
         1 AS order_index
  UNION ALL
  SELECT 'FILL_BLANK',
         'Imprime los números 1, 2, 3 (incluyendo el 3).',
         'let i = 1;\nwhile (i ___ 3) {\n  console.log(i);\n  i++;\n}',
         '["<=", "<", ">=", "==="]',
         '{"accepted":["<="],"display":"<="}',
         'Con <= 3, el ciclo se ejecuta para 1, 2 y 3, y se detiene en 4.',
         2
  UNION ALL
  SELECT 'ORDER_LINES',
         'Ordena las líneas para sumar los números del 1 al 5 (suma debe valer 15, no 20).',
         NULL,
         '["  i++;", "while (i <= 5) {", "}", "let i = 1, suma = 0;", "  suma += i;"]',
         '{"lines":["let i = 1, suma = 0;","while (i <= 5) {","  suma += i;","  i++;","}"],"display":"let i = 1, suma = 0;\\nwhile (i <= 5) {\\n  suma += i;\\n  i++;\\n}"}',
         'Debes sumar i antes de incrementarlo, o te saltarías el 1 y sumarías el 6.',
         3
  UNION ALL
  SELECT 'MULTIPLE_CHOICE',
         '¿Qué ocurre si olvidas incrementar el contador dentro de un while?',
         NULL,
         '["Suma 1 automáticamente", "Se produce un ciclo infinito", "No entra nunca", "Salta a la siguiente función"]',
         '{"accepted":["Se produce un ciclo infinito"],"display":"Se produce un ciclo infinito"}',
         'Si la condición nunca cambia a false, el ciclo sigue repitiéndose indefinidamente.',
         4
  UNION ALL
  SELECT 'FILL_BLANK',
         'Avanza el contador n de 1 en 1.',
         'let n = 0;\nwhile (n < 5) {\n  console.log(n);\n  ___;\n}',
         '["n++", "n--", "n + 1", "n = 0"]',
         '{"accepted":["n++","++n","n+=1","n=n+1"],"display":"n++"}',
         'n++ incrementa n en 1 en cada vuelta para que la condición llegue a ser falsa.',
         5
) q
WHERE l.slug = 'while';

-- Lección 4: Ciclos for
INSERT INTO lesson_questions (lesson_id, question_type, prompt, code_snippet, options_json, correct_answer_json, explanation, order_index)
SELECT l.id, q.question_type, q.prompt, q.code_snippet, q.options_json, q.correct_answer_json, q.explanation, q.order_index
FROM lessons l
JOIN (
  SELECT 'MULTIPLE_CHOICE' AS question_type,
         'En for (let i = 0; i < 4; i++), ¿cuál es el último valor de i dentro del ciclo?' AS prompt,
         NULL AS code_snippet,
         '["2", "3", "4", "5"]' AS options_json,
         '{"accepted":["3"],"display":"3"}' AS correct_answer_json,
         'i < 4 se cumple para 0, 1, 2, 3; al llegar a 4, el ciclo termina.' AS explanation,
         1 AS order_index
  UNION ALL
  SELECT 'FILL_BLANK',
         'Repite el ciclo exactamente 5 veces (i de 0 a 4).',
         'for (let i = 0; ___; i++) {\n  console.log(i);\n}',
         '["i < 5", "i <= 5", "i > 5", "i === 5"]',
         '{"accepted":["i<5","i<=4","i!==5"],"display":"i < 5"}',
         'Empezando en 0, la condición i < 5 (o i <= 4 / i !== 5) recorre 0, 1, 2, 3, 4.',
         2
  UNION ALL
  SELECT 'ORDER_LINES',
         'Ordena las líneas para calcular 5! (factorial de 5) en r e imprimirlo.',
         NULL,
         '["console.log(r);", "  r = r * i;", "let r = 1;", "}", "for (let i = 2; i <= 5; i++) {"]',
         '{"lines":["let r = 1;","for (let i = 2; i <= 5; i++) {","  r = r * i;","}","console.log(r);"],"display":"let r = 1;\\nfor (let i = 2; i <= 5; i++) {\\n  r = r * i;\\n}\\nconsole.log(r);"}',
         'El acumulador inicia en 1, se multiplica dentro del for y se imprime al terminar.',
         3
  UNION ALL
  SELECT 'MULTIPLE_CHOICE',
         '¿Qué instrucción interrumpe y sale inmediatamente de un ciclo for?',
         NULL,
         '["stop", "exit", "break", "continue"]',
         '{"accepted":["break"],"display":"break"}',
         'break termina el ciclo de inmediato; continue solo salta a la siguiente iteración.',
         4
  UNION ALL
  SELECT 'FILL_BLANK',
         'Recorre solo números pares (0, 2, 4, 6).',
         'for (let i = 0; i <= 6; ___) {\n  console.log(i);\n}',
         '["i += 2", "i++", "i *= 2", "i -= 2"]',
         '{"accepted":["i+=2","i=i+2"],"display":"i += 2"}',
         'i += 2 suma 2 en cada vuelta, visitando únicamente los pares.',
         5
) q
WHERE l.slug = 'for';

-- Lección 5: Arreglos
INSERT INTO lesson_questions (lesson_id, question_type, prompt, code_snippet, options_json, correct_answer_json, explanation, order_index)
SELECT l.id, q.question_type, q.prompt, q.code_snippet, q.options_json, q.correct_answer_json, q.explanation, q.order_index
FROM lessons l
JOIN (
  SELECT 'MULTIPLE_CHOICE' AS question_type,
         '¿Cuál es el índice del primer elemento de un arreglo?' AS prompt,
         NULL AS code_snippet,
         '["-1", "0", "1", "Depende del tamaño"]' AS options_json,
         '{"accepted":["0"],"display":"0"}' AS correct_answer_json,
         'En JavaScript los arreglos empiezan en el índice 0.' AS explanation,
         1 AS order_index
  UNION ALL
  SELECT 'FILL_BLANK',
         'Obtén la cantidad de elementos del arreglo nums.',
         'const cantidad = nums.___;',
         '["length", "size", "count", "len"]',
         '{"accepted":["length"],"display":"length"}',
         'La propiedad .length devuelve cuántos elementos tiene un arreglo.',
         2
  UNION ALL
  SELECT 'ORDER_LINES',
         'Ordena las líneas para crear un arreglo vacío, agregar "a", luego "b" al final e imprimir ["a", "b"].',
         NULL,
         '["lista.push(\\"b\\");", "console.log(lista);", "const lista = [];", "lista.push(\\"a\\");"]',
         '{"lines":["const lista = [];","lista.push(\\"a\\");","lista.push(\\"b\\");","console.log(lista);"],"display":"const lista = [];\\nlista.push(\\"a\\");\\nlista.push(\\"b\\");\\nconsole.log(lista);"}',
         'push() agrega al final, por eso "a" debe agregarse antes que "b".',
         3
  UNION ALL
  SELECT 'MULTIPLE_CHOICE',
         '¿Qué método elimina y devuelve el último elemento de un arreglo?',
         NULL,
         '["push()", "pop()", "shift()", "slice()"]',
         '{"accepted":["pop()"],"display":"pop()"}',
         'pop() quita el último elemento; push() agrega uno al final.',
         4
  UNION ALL
  SELECT 'FILL_BLANK',
         'Accede al último elemento de un arreglo no vacío a.',
         'const ultimo = a[___];',
         '["a.length - 1", "a.length", "a.length + 1", "0"]',
         '{"accepted":["a.length-1"],"display":"a.length - 1"}',
         'Como los índices van de 0 a length - 1, el último está en a[a.length - 1].',
         5
) q
WHERE l.slug = 'arr';

-- Lección 6: Funciones
INSERT INTO lesson_questions (lesson_id, question_type, prompt, code_snippet, options_json, correct_answer_json, explanation, order_index)
SELECT l.id, q.question_type, q.prompt, q.code_snippet, q.options_json, q.correct_answer_json, q.explanation, q.order_index
FROM lessons l
JOIN (
  SELECT 'MULTIPLE_CHOICE' AS question_type,
         '¿Qué devuelve una función en JavaScript si no tiene return?' AS prompt,
         NULL AS code_snippet,
         '["null", "0", "false", "undefined"]' AS options_json,
         '{"accepted":["undefined"],"display":"undefined"}' AS correct_answer_json,
         'Toda función sin return explícito devuelve undefined.' AS explanation,
         1 AS order_index
  UNION ALL
  SELECT 'FILL_BLANK',
         'Devuelve el resultado de sumar a y b.',
         'function sumar(a, b) {\n  ___ a + b;\n}',
         '["return", "console.log", "let", "yield"]',
         '{"accepted":["return"],"display":"return"}',
         'return entrega el resultado de la función al código que la llamó.',
         2
  UNION ALL
  SELECT 'ORDER_LINES',
         'Ordena las líneas para definir primero cuadrado(n), guardar cuadrado(4) en res e imprimir 16.',
         NULL,
         '["console.log(res);", "  return n * n;", "const res = cuadrado(4);", "function cuadrado(n) {", "}"]',
         '{"lines":["function cuadrado(n) {","  return n * n;","}","const res = cuadrado(4);","console.log(res);"],"display":"function cuadrado(n) {\\n  return n * n;\\n}\\nconst res = cuadrado(4);\\nconsole.log(res);"}',
         'Primero se define la función, luego se invoca guardando su retorno y al final se imprime.',
         3
  UNION ALL
  SELECT 'MULTIPLE_CHOICE',
         'En function saludar(nombre) { ... }, ¿cómo se llama nombre?',
         NULL,
         '["Retorno", "Parámetro", "Ciclo", "Arreglo"]',
         '{"accepted":["Parámetro"],"display":"Parámetro"}',
         'Los parámetros son las variables que recibe la función en su definición.',
         4
  UNION ALL
  SELECT 'FILL_BLANK',
         'Ejecuta la función saludar pasándole "Ana".',
         'const msg = ___("Ana");',
         '["saludar", "function", "return", "console.log"]',
         '{"accepted":["saludar"],"display":"saludar"}',
         'Para invocar una función se escribe su nombre seguido de paréntesis y sus argumentos.',
         5
) q
WHERE l.slug = 'fn';
