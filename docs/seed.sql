-- ============================================================================
-- AdaptaCode - Datos semilla para MySQL 8.0+
-- Ejecutar después de docs/schema.sql en MySQL Workbench o CLI mysql.
-- Nota: el backend Spring Boot también puede sembrar estos datos al iniciar
-- cuando la propiedad adaptacode.seed-demo=true está activa.
-- ============================================================================

USE adaptacode;

-- Usuarios demo (contraseña de ejemplo: sustituir hash al usar fuera de entorno local)
INSERT INTO users (email, password_hash, full_name, role, xp, current_streak, timezone)
VALUES
  ('docente@demo.mx', '$2a$10$7EqJtq98hPqEX7fNZaFWoOhi5E0S5Z6q3Q6x5F6n4U7Q5u1K3xX8a', 'Prof. Jorge Salinas', 'TEACHER', 0, 0, 'America/Mexico_City'),
  ('alumno@demo.mx',  '$2a$10$7EqJtq98hPqEX7fNZaFWoOhi5E0S5Z6q3Q6x5F6n4U7Q5u1K3xX8a', 'Alumno Demo', 'STUDENT', 0, 0, 'America/Mexico_City')
ON DUPLICATE KEY UPDATE full_name = VALUES(full_name);

SET @teacher_id = (SELECT id FROM users WHERE email = 'docente@demo.mx' LIMIT 1);
SET @student_id = (SELECT id FROM users WHERE email = 'alumno@demo.mx' LIMIT 1);

-- Código de invitación para nuevos docentes
INSERT INTO teacher_invites (code, created_by, expires_at)
VALUES ('DOCENTE-ADAPTA-2026', @teacher_id, DATE_ADD(NOW(), INTERVAL 365 DAY))
ON DUPLICATE KEY UPDATE expires_at = VALUES(expires_at);

-- Curso inicial
INSERT INTO courses (slug, title, description, language, teacher_id, join_code, adaptive_config_json)
VALUES (
  'prog1-js-a',
  'Programación I — Grupo A',
  'Curso introductorio de lógica de programación en JavaScript con ruta adaptativa.',
  'JAVASCRIPT',
  @teacher_id,
  'PROG1-JS',
  '{"reviewWindow":5,"reviewMinAttempts":4,"reviewThreshold":0.5,"levelUpWindow":5,"levelUpMinAttempts":3,"levelUpThreshold":0.85}'
)
ON DUPLICATE KEY UPDATE title = VALUES(title);

SET @course_id = (SELECT id FROM courses WHERE slug = 'prog1-js-a' LIMIT 1);

-- Inscripción del estudiante demo
INSERT INTO enrollments (course_id, student_id, status)
VALUES (@course_id, @student_id, 'ACTIVE')
ON DUPLICATE KEY UPDATE status = 'ACTIVE';

-- 6 temas del curso
INSERT INTO topics (course_id, slug, title, short_title, order_index)
VALUES
  (@course_id, 'var',   'Variables y operadores', 'Variables',     1),
  (@course_id, 'if',    'Condicionales',          'Condicionales', 2),
  (@course_id, 'while', 'Ciclos while',           'Ciclos while',  3),
  (@course_id, 'for',   'Ciclos for',             'Ciclos for',    4),
  (@course_id, 'arr',   'Arreglos',               'Arreglos',      5),
  (@course_id, 'fn',    'Funciones',              'Funciones',     6)
ON DUPLICATE KEY UPDATE title = VALUES(title), short_title = VALUES(short_title);

SET @t_var   = (SELECT id FROM topics WHERE course_id = @course_id AND slug = 'var' LIMIT 1);
SET @t_if    = (SELECT id FROM topics WHERE course_id = @course_id AND slug = 'if' LIMIT 1);
SET @t_while = (SELECT id FROM topics WHERE course_id = @course_id AND slug = 'while' LIMIT 1);
SET @t_for   = (SELECT id FROM topics WHERE course_id = @course_id AND slug = 'for' LIMIT 1);
SET @t_arr   = (SELECT id FROM topics WHERE course_id = @course_id AND slug = 'arr' LIMIT 1);
SET @t_fn    = (SELECT id FROM topics WHERE course_id = @course_id AND slug = 'fn' LIMIT 1);

-- 18 ejercicios base
INSERT INTO exercises (topic_id, slug, title, difficulty, fn_name, prompt, starter_code, cases_json, hints_json, order_index)
VALUES
  (@t_var, 'v1', 'Área de un rectángulo', 1, 'area',
   'Escribe la función area(base, altura) que regrese el área del rectángulo.',
   'function area(base, altura) {\n  // tu código aquí\n}\n',
   '[[[3,4],12],[[10,2],20],[[0,5],0]]',
   '["Piensa en la fórmula del área. ¿Qué operador une base y altura?","Tu función necesita devolver un valor con return, no solo calcularlo.","Usa: return base * altura;"]',
   1),

  (@t_var, 'v2', 'Saludo personalizado', 1, 'saludo',
   'saludo(nombre) debe regresar el texto "Hola, <nombre>!". Ejemplo: saludo("Ana") → "Hola, Ana!".',
   'function saludo(nombre) {\n  \n}\n',
   '[[["Ana"],"Hola, Ana!"],[["Luis"],"Hola, Luis!"]]',
   '["Necesitas unir (concatenar) texto fijo con la variable.","Revisa comas, espacio y el signo de cierre. El texto debe coincidir exacto.","return \\"Hola, \\" + nombre + \\"!\\";"]',
   2),

  (@t_var, 'v3', 'Promedio de tres notas', 2, 'promedio',
   'promedio(a, b, c) regresa el promedio de las tres calificaciones.',
   'function promedio(a, b, c) {\n  \n}\n',
   '[[[6,8,10],8],[[10,10,10],10],[[5,5,8],6]]',
   '["Un promedio es la suma entre la cantidad de datos.","Cuidado con la precedencia: a + b + c / 3 no divide la suma completa.","return (a + b + c) / 3;"]',
   3),

  (@t_if, 'i1', '¿Es par?', 1, 'esPar',
   'esPar(n) regresa true si n es par y false si no.',
   'function esPar(n) {\n  \n}\n',
   '[[[4],true],[[7],false],[[0],true]]',
   '["¿Qué operación te dice lo que sobra al dividir entre 2?","El operador % da el residuo. ¿Qué residuo tiene un número par?","return n % 2 === 0;"]',
   1),

  (@t_if, 'i2', 'Clasificar edad', 2, 'clasificaEdad',
   'clasificaEdad(e): menor de 12 → "niño", de 12 a 17 → "adolescente", 18 o más → "adulto".',
   'function clasificaEdad(e) {\n  \n}\n',
   '[[[5],"niño"],[[12],"adolescente"],[[17],"adolescente"],[[18],"adulto"]]',
   '["Hay tres rangos, así que necesitas más de un if.","Revisa los límites: 12 ya es adolescente y 18 ya es adulto. ¿< o <=?","if (e < 12) return \\"niño\\"; if (e < 18) return \\"adolescente\\"; return \\"adulto\\";"]',
   2),

  (@t_if, 'i3', 'El mayor de tres', 3, 'mayor',
   'mayor(a, b, c) regresa el más grande de los tres números sin usar Math.max.',
   'function mayor(a, b, c) {\n  \n}\n',
   '[[[1,2,3],3],[[9,2,3],9],[[4,8,3],8],[[5,5,5],5]]',
   '["Empieza suponiendo que a es el mayor y compara contra los demás.","Guarda el mayor en una variable y actualízala si b o c lo superan.","let m = a; if (b > m) m = b; if (c > m) m = c; return m;"]',
   3),

  (@t_while, 'w1', 'Suma hasta n', 1, 'sumaHasta',
   'sumaHasta(n) regresa 1 + 2 + ... + n usando un ciclo while.',
   'function sumaHasta(n) {\n  \n}\n',
   '[[[1],1],[[5],15],[[10],55],[[0],0]]',
   '["Necesitas un contador y un acumulador.","Cada vuelta debe cambiar el contador, si no el ciclo nunca termina.","let s = 0, i = 1; while (i <= n) { s += i; i++; } return s;"]',
   1),

  (@t_while, 'w2', 'Contar dígitos', 2, 'contarDigitos',
   'contarDigitos(n) regresa cuántos dígitos tiene el entero n (n ≥ 1) sin convertirlo a texto.',
   'function contarDigitos(n) {\n  \n}\n',
   '[[[7],1],[[45],2],[[1000],4],[[99999],5]]',
   '["¿Qué pasa con un número si lo divides entre 10 y quitas los decimales?","Usa Math.floor(n / 10) y cuenta cuántas veces puedes hacerlo hasta llegar a 0.","let c = 0; while (n > 0) { n = Math.floor(n / 10); c++; } return c;"]',
   2),

  (@t_while, 'w3', 'Pasos de Collatz', 3, 'collatz',
   'collatz(n): si n es par se divide entre 2, si es impar se hace 3n+1. Regresa cuántos pasos tarda en llegar a 1.',
   'function collatz(n) {\n  \n}\n',
   '[[[1],0],[[6],8],[[7],16],[[27],111]]',
   '["La condición de paro es n === 1. Cuenta cada transformación.","Dentro del ciclo decide con un if si n es par o impar.","let p = 0; while (n !== 1) { n = n % 2 === 0 ? n / 2 : 3 * n + 1; p++; } return p;"]',
   3),

  (@t_for, 'f1', 'Tabla de multiplicar', 1, 'tabla',
   'tabla(n) regresa un arreglo con 10 textos: "n x 1 = ..", hasta "n x 10 = ..". Ejemplo con 5: ["5 x 1 = 5", ...].',
   'function tabla(n) {\n  const r = [];\n  \n  return r;\n}\n',
   '[[[2],["2 x 1 = 2","2 x 2 = 4","2 x 3 = 6","2 x 4 = 8","2 x 5 = 10","2 x 6 = 12","2 x 7 = 14","2 x 8 = 16","2 x 9 = 18","2 x 10 = 20"]],[[1],["1 x 1 = 1","1 x 2 = 2","1 x 3 = 3","1 x 4 = 4","1 x 5 = 5","1 x 6 = 6","1 x 7 = 7","1 x 8 = 8","1 x 9 = 9","1 x 10 = 10"]]]',
   '["Un for que vaya de 1 a 10 y agregue un texto por vuelta.","Dentro del ciclo usa la misma variable del for (por ejemplo i) en el texto y en la multiplicación.","for (let i = 1; i <= 10; i++) r.push(n + \\" x \\" + i + \\" = \\" + n * i);"]',
   1),

  (@t_for, 'f2', 'Factorial', 2, 'factorial',
   'factorial(n) regresa n! con un ciclo for. factorial(0) es 1.',
   'function factorial(n) {\n  \n}\n',
   '[[[0],1],[[1],1],[[5],120],[[8],40320]]',
   '["Multiplica todos los números de 1 a n. ¿Con qué valor inicia el acumulador?","Inicia en 1, no en 0, o todo te dará 0.","let r = 1; for (let i = 2; i <= n; i++) r *= i; return r;"]',
   2),

  (@t_for, 'f3', 'Contar vocales', 2, 'contarVocales',
   'contarVocales(texto) regresa cuántas vocales (a, e, i, o, u, sin acentos, minúsculas) tiene el texto.',
   'function contarVocales(texto) {\n  \n}\n',
   '[[["hola"],2],[["programacion"],5],[["xyz"],0],[["aeiou"],5]]',
   '["Recorre el texto letra por letra con un for.","Puedes preguntar si \\"aeiou\\".includes(letra).","let c = 0; for (const l of texto) if (\\"aeiou\\".includes(l)) c++; return c;"]',
   3),

  (@t_arr, 'a1', 'Suma de un arreglo', 1, 'sumaArreglo',
   'sumaArreglo(a) regresa la suma de todos los elementos.',
   'function sumaArreglo(a) {\n  \n}\n',
   '[[[[1,2,3]],6],[[[]],0],[[[10,-4,6]],12]]',
   '["Recorre el arreglo con un índice de 0 a a.length - 1.","El primer índice es 0 y el último es a.length - 1. Si usas <= a.length te pasas.","let s = 0; for (let i = 0; i < a.length; i++) s += a[i]; return s;"]',
   1),

  (@t_arr, 'a2', 'Valor máximo', 2, 'maximo',
   'maximo(a) regresa el mayor elemento de un arreglo no vacío, sin usar Math.max.',
   'function maximo(a) {\n  \n}\n',
   '[[[[3,9,2]],9],[[[-5,-2,-9]],-2],[[[7]],7]]',
   '["Guarda el mejor valor visto hasta ahora.","No inicies el máximo en 0: falla con números negativos. Inicia con a[0].","let m = a[0]; for (let i = 1; i < a.length; i++) if (a[i] > m) m = a[i]; return m;"]',
   2),

  (@t_arr, 'a3', 'Invertir arreglo', 3, 'invertir',
   'invertir(a) regresa un arreglo nuevo con los elementos en orden inverso, sin usar reverse().',
   'function invertir(a) {\n  \n}\n',
   '[[[[1,2,3]],[3,2,1]],[[[]],[]],[[["a","b"]],["b","a"]]]',
   '["Recorre desde el final hacia el inicio.","Crea un arreglo nuevo y usa push con a[i] mientras i baja.","const r = []; for (let i = a.length - 1; i >= 0; i--) r.push(a[i]); return r;"]',
   3),

  (@t_fn, 'n1', '¿Es primo?', 2, 'esPrimo',
   'esPrimo(n) regresa true si n es primo. 0 y 1 no lo son.',
   'function esPrimo(n) {\n  \n}\n',
   '[[[2],true],[[1],false],[[9],false],[[13],true],[[100],false]]',
   '["Un primo solo se divide entre 1 y él mismo. Prueba divisores.","Descarta n < 2 primero. Luego prueba divisores desde 2 hasta la raíz de n.","if (n < 2) return false; for (let i = 2; i * i <= n; i++) if (n % i === 0) return false; return true;"]',
   1),

  (@t_fn, 'n2', 'Fibonacci', 3, 'fib',
   'fib(n) regresa el n-ésimo número de Fibonacci con fib(0)=0 y fib(1)=1.',
   'function fib(n) {\n  \n}\n',
   '[[[0],0],[[1],1],[[7],13],[[20],6765]]',
   '["Cada término es la suma de los dos anteriores.","Guarda los dos últimos valores en variables y avanza n veces.","let a = 0, b = 1; for (let i = 0; i < n; i++) { [a, b] = [b, a + b]; } return a;"]',
   2),

  (@t_fn, 'n3', 'Palíndromo', 3, 'esPalindromo',
   'esPalindromo(texto) regresa true si se lee igual al derecho y al revés, ignorando espacios y mayúsculas.',
   'function esPalindromo(texto) {\n  \n}\n',
   '[[["oso"],true],[["Anita lava la tina"],true],[["hola"],false],[[""],true]]',
   '["Primero normaliza: quita espacios y pasa a minúsculas.","Compara el texto con su versión invertida, o compara extremos hacia el centro.","const t = texto.toLowerCase().split(\\" \\").join(\\"\\"); return t === t.split(\\"\\").reverse().join(\\"\\");"]',
   3)
ON DUPLICATE KEY UPDATE
  title = VALUES(title),
  prompt = VALUES(prompt),
  cases_json = VALUES(cases_json),
  hints_json = VALUES(hints_json);
