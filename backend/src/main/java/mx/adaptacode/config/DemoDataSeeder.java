package mx.adaptacode.config;

import com.fasterxml.jackson.databind.ObjectMapper;
import mx.adaptacode.dto.CourseDtos.AdaptiveConfig;
import mx.adaptacode.entity.*;
import mx.adaptacode.repository.*;
import org.springframework.boot.CommandLineRunner;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;
import java.util.List;

@Component
@ConditionalOnProperty(name = "adaptacode.seed-demo", havingValue = "true", matchIfMissing = true)
public class DemoDataSeeder implements CommandLineRunner {

    private final UserRepository userRepository;
    private final TeacherInviteRepository inviteRepository;
    private final CourseRepository courseRepository;
    private final EnrollmentRepository enrollmentRepository;
    private final TopicRepository topicRepository;
    private final ExerciseRepository exerciseRepository;
    private final PasswordEncoder passwordEncoder;
    private final ObjectMapper objectMapper;

    public DemoDataSeeder(
            UserRepository userRepository,
            TeacherInviteRepository inviteRepository,
            CourseRepository courseRepository,
            EnrollmentRepository enrollmentRepository,
            TopicRepository topicRepository,
            ExerciseRepository exerciseRepository,
            PasswordEncoder passwordEncoder,
            ObjectMapper objectMapper
    ) {
        this.userRepository = userRepository;
        this.inviteRepository = inviteRepository;
        this.courseRepository = courseRepository;
        this.enrollmentRepository = enrollmentRepository;
        this.topicRepository = topicRepository;
        this.exerciseRepository = exerciseRepository;
        this.passwordEncoder = passwordEncoder;
        this.objectMapper = objectMapper;
    }

    @Override
    @Transactional
    public void run(String... args) throws Exception {
        if (courseRepository.count() > 0) {
            return;
        }

        User teacher = userRepository.findByEmailIgnoreCase("docente@demo.mx").orElseGet(() -> {
            User u = new User();
            u.setEmail("docente@demo.mx");
            u.setFullName("Prof. Jorge Salinas");
            u.setRole(Role.TEACHER);
            u.setPasswordHash(passwordEncoder.encode("demo123"));
            return userRepository.save(u);
        });

        User student = userRepository.findByEmailIgnoreCase("alumno@demo.mx").orElseGet(() -> {
            User u = new User();
            u.setEmail("alumno@demo.mx");
            u.setFullName("Alumno Demo");
            u.setRole(Role.STUDENT);
            u.setPasswordHash(passwordEncoder.encode("demo123"));
            return userRepository.save(u);
        });

        if (inviteRepository.findByCode("DOCENTE-ADAPTA-2026").isEmpty()) {
            TeacherInvite invite = new TeacherInvite();
            invite.setCode("DOCENTE-ADAPTA-2026");
            invite.setCreatedBy(teacher);
            invite.setExpiresAt(LocalDateTime.now().plusDays(365));
            inviteRepository.save(invite);
        }

        Course course = new Course();
        course.setSlug("prog1-js-a");
        course.setTitle("Programación I — Grupo A");
        course.setDescription("Curso introductorio de lógica de programación en JavaScript con ruta adaptativa.");
        course.setTeacher(teacher);
        course.setJoinCode("PROG1-JS");
        course.setAdaptiveConfigJson(objectMapper.writeValueAsString(AdaptiveConfig.defaults()));
        course = courseRepository.save(course);

        Enrollment enrollment = new Enrollment();
        enrollment.setCourse(course);
        enrollment.setStudent(student);
        enrollment.setStatus(EnrollmentStatus.ACTIVE);
        enrollmentRepository.save(enrollment);

        Topic tVar = saveTopic(course, "var", "Variables y operadores", "Variables", 1);
        Topic tIf = saveTopic(course, "if", "Condicionales", "Condicionales", 2);
        Topic tWhile = saveTopic(course, "while", "Ciclos while", "Ciclos while", 3);
        Topic tFor = saveTopic(course, "for", "Ciclos for", "Ciclos for", 4);
        Topic tArr = saveTopic(course, "arr", "Arreglos", "Arreglos", 5);
        Topic tFn = saveTopic(course, "fn", "Funciones", "Funciones", 6);

        seedExercises(tVar, tIf, tWhile, tFor, tArr, tFn);
    }

    private Topic saveTopic(Course course, String slug, String title, String shortTitle, int order) {
        Topic t = new Topic();
        t.setCourse(course);
        t.setSlug(slug);
        t.setTitle(title);
        t.setShortTitle(shortTitle);
        t.setOrderIndex(order);
        return topicRepository.save(t);
    }

    private void seedExercises(Topic tVar, Topic tIf, Topic tWhile, Topic tFor, Topic tArr, Topic tFn) throws Exception {
        saveEx(tVar, "v1", "Área de un rectángulo", 1, "area",
                "Escribe la función area(base, altura) que regrese el área del rectángulo.",
                "function area(base, altura) {\n  // tu código aquí\n}\n",
                "[[[3,4],12],[[10,2],20],[[0,5],0]]",
                List.of("Piensa en la fórmula del área. ¿Qué operador une base y altura?",
                        "Tu función necesita devolver un valor con return, no solo calcularlo.",
                        "Usa: return base * altura;"), 1);

        saveEx(tVar, "v2", "Saludo personalizado", 1, "saludo",
                "saludo(nombre) debe regresar el texto \"Hola, <nombre>!\". Ejemplo: saludo(\"Ana\") → \"Hola, Ana!\".",
                "function saludo(nombre) {\n  \n}\n",
                "[[[\"Ana\"],\"Hola, Ana!\"],[[\"Luis\"],\"Hola, Luis!\"]]",
                List.of("Necesitas unir (concatenar) texto fijo con la variable.",
                        "Revisa comas, espacio y el signo de cierre. El texto debe coincidir exacto.",
                        "return \"Hola, \" + nombre + \"!\";"), 2);

        saveEx(tVar, "v3", "Promedio de tres notas", 2, "promedio",
                "promedio(a, b, c) regresa el promedio de las tres calificaciones.",
                "function promedio(a, b, c) {\n  \n}\n",
                "[[[6,8,10],8],[[10,10,10],10],[[5,5,8],6]]",
                List.of("Un promedio es la suma entre la cantidad de datos.",
                        "Cuidado con la precedencia: a + b + c / 3 no divide la suma completa.",
                        "return (a + b + c) / 3;"), 3);

        saveEx(tIf, "i1", "¿Es par?", 1, "esPar",
                "esPar(n) regresa true si n es par y false si no.",
                "function esPar(n) {\n  \n}\n",
                "[[[4],true],[[7],false],[[0],true]]",
                List.of("¿Qué operación te dice lo que sobra al dividir entre 2?",
                        "El operador % da el residuo. ¿Qué residuo tiene un número par?",
                        "return n % 2 === 0;"), 1);

        saveEx(tIf, "i2", "Clasificar edad", 2, "clasificaEdad",
                "clasificaEdad(e): menor de 12 → \"niño\", de 12 a 17 → \"adolescente\", 18 o más → \"adulto\".",
                "function clasificaEdad(e) {\n  \n}\n",
                "[[[5],\"niño\"],[[12],\"adolescente\"],[[17],\"adolescente\"],[[18],\"adulto\"]]",
                List.of("Hay tres rangos, así que necesitas más de un if.",
                        "Revisa los límites: 12 ya es adolescente y 18 ya es adulto. ¿< o <=?",
                        "if (e < 12) return \"niño\"; if (e < 18) return \"adolescente\"; return \"adulto\";"), 2);

        saveEx(tIf, "i3", "El mayor de tres", 3, "mayor",
                "mayor(a, b, c) regresa el más grande de los tres números sin usar Math.max.",
                "function mayor(a, b, c) {\n  \n}\n",
                "[[[1,2,3],3],[[9,2,3],9],[[4,8,3],8],[[5,5,5],5]]",
                List.of("Empieza suponiendo que a es el mayor y compara contra los demás.",
                        "Guarda el mayor en una variable y actualízala si b o c lo superan.",
                        "let m = a; if (b > m) m = b; if (c > m) m = c; return m;"), 3);

        saveEx(tWhile, "w1", "Suma hasta n", 1, "sumaHasta",
                "sumaHasta(n) regresa 1 + 2 + ... + n usando un ciclo while.",
                "function sumaHasta(n) {\n  \n}\n",
                "[[[1],1],[[5],15],[[10],55],[[0],0]]",
                List.of("Necesitas un contador y un acumulador.",
                        "Cada vuelta debe cambiar el contador, si no el ciclo nunca termina.",
                        "let s = 0, i = 1; while (i <= n) { s += i; i++; } return s;"), 1);

        saveEx(tWhile, "w2", "Contar dígitos", 2, "contarDigitos",
                "contarDigitos(n) regresa cuántos dígitos tiene el entero n (n ≥ 1) sin convertirlo a texto.",
                "function contarDigitos(n) {\n  \n}\n",
                "[[[7],1],[[45],2],[[1000],4],[[99999],5]]",
                List.of("¿Qué pasa con un número si lo divides entre 10 y quitas los decimales?",
                        "Usa Math.floor(n / 10) y cuenta cuántas veces puedes hacerlo hasta llegar a 0.",
                        "let c = 0; while (n > 0) { n = Math.floor(n / 10); c++; } return c;"), 2);

        saveEx(tWhile, "w3", "Pasos de Collatz", 3, "collatz",
                "collatz(n): si n es par se divide entre 2, si es impar se hace 3n+1. Regresa cuántos pasos tarda en llegar a 1.",
                "function collatz(n) {\n  \n}\n",
                "[[[1],0],[[6],8],[[7],16],[[27],111]]",
                List.of("La condición de paro es n === 1. Cuenta cada transformación.",
                        "Dentro del ciclo decide con un if si n es par o impar.",
                        "let p = 0; while (n !== 1) { n = n % 2 === 0 ? n / 2 : 3 * n + 1; p++; } return p;"), 3);

        saveEx(tFor, "f1", "Tabla de multiplicar", 1, "tabla",
                "tabla(n) regresa un arreglo con 10 textos: \"n x 1 = ..\", hasta \"n x 10 = ..\". Ejemplo con 5: [\"5 x 1 = 5\", ...].",
                "function tabla(n) {\n  const r = [];\n  \n  return r;\n}\n",
                "[[[2],[\"2 x 1 = 2\",\"2 x 2 = 4\",\"2 x 3 = 6\",\"2 x 4 = 8\",\"2 x 5 = 10\",\"2 x 6 = 12\",\"2 x 7 = 14\",\"2 x 8 = 16\",\"2 x 9 = 18\",\"2 x 10 = 20\"]],[[1],[\"1 x 1 = 1\",\"1 x 2 = 2\",\"1 x 3 = 3\",\"1 x 4 = 4\",\"1 x 5 = 5\",\"1 x 6 = 6\",\"1 x 7 = 7\",\"1 x 8 = 8\",\"1 x 9 = 9\",\"1 x 10 = 10\"]]]",
                List.of("Un for que vaya de 1 a 10 y agregue un texto por vuelta.",
                        "Dentro del ciclo usa la misma variable del for (por ejemplo i) en el texto y en la multiplicación.",
                        "for (let i = 1; i <= 10; i++) r.push(n + \" x \" + i + \" = \" + n * i);"), 1);

        saveEx(tFor, "f2", "Factorial", 2, "factorial",
                "factorial(n) regresa n! con un ciclo for. factorial(0) es 1.",
                "function factorial(n) {\n  \n}\n",
                "[[[0],1],[[1],1],[[5],120],[[8],40320]]",
                List.of("Multiplica todos los números de 1 a n. ¿Con qué valor inicia el acumulador?",
                        "Inicia en 1, no en 0, o todo te dará 0.",
                        "let r = 1; for (let i = 2; i <= n; i++) r *= i; return r;"), 2);

        saveEx(tFor, "f3", "Contar vocales", 2, "contarVocales",
                "contarVocales(texto) regresa cuántas vocales (a, e, i, o, u, sin acentos, minúsculas) tiene el texto.",
                "function contarVocales(texto) {\n  \n}\n",
                "[[[\"hola\"],2],[[\"programacion\"],5],[[\"xyz\"],0],[[\"aeiou\"],5]]",
                List.of("Recorre el texto letra por letra con un for.",
                        "Puedes preguntar si \"aeiou\".includes(letra).",
                        "let c = 0; for (const l of texto) if (\"aeiou\".includes(l)) c++; return c;"), 3);

        saveEx(tArr, "a1", "Suma de un arreglo", 1, "sumaArreglo",
                "sumaArreglo(a) regresa la suma de todos los elementos.",
                "function sumaArreglo(a) {\n  \n}\n",
                "[[[[1,2,3]],6],[[[]],0],[[[10,-4,6]],12]]",
                List.of("Recorre el arreglo con un índice de 0 a a.length - 1.",
                        "El primer índice es 0 y el último es a.length - 1. Si usas <= a.length te pasas.",
                        "let s = 0; for (let i = 0; i < a.length; i++) s += a[i]; return s;"), 1);

        saveEx(tArr, "a2", "Valor máximo", 2, "maximo",
                "maximo(a) regresa el mayor elemento de un arreglo no vacío, sin usar Math.max.",
                "function maximo(a) {\n  \n}\n",
                "[[[[3,9,2]],9],[[[-5,-2,-9]],-2],[[[7]],7]]",
                List.of("Guarda el mejor valor visto hasta ahora.",
                        "No inicies el máximo en 0: falla con números negativos. Inicia con a[0].",
                        "let m = a[0]; for (let i = 1; i < a.length; i++) if (a[i] > m) m = a[i]; return m;"), 2);

        saveEx(tArr, "a3", "Invertir arreglo", 3, "invertir",
                "invertir(a) regresa un arreglo nuevo con los elementos en orden inverso, sin usar reverse().",
                "function invertir(a) {\n  \n}\n",
                "[[[[1,2,3]],[3,2,1]],[[[]],[]],[[[\"a\",\"b\"]],[\"b\",\"a\"]]]",
                List.of("Recorre desde el final hacia el inicio.",
                        "Crea un arreglo nuevo y usa push con a[i] mientras i baja.",
                        "const r = []; for (let i = a.length - 1; i >= 0; i--) r.push(a[i]); return r;"), 3);

        saveEx(tFn, "n1", "¿Es primo?", 2, "esPrimo",
                "esPrimo(n) regresa true si n es primo. 0 y 1 no lo son.",
                "function esPrimo(n) {\n  \n}\n",
                "[[[2],true],[[1],false],[[9],false],[[13],true],[[100],false]]",
                List.of("Un primo solo se divide entre 1 y él mismo. Prueba divisores.",
                        "Descarta n < 2 primero. Luego prueba divisores desde 2 hasta la raíz de n.",
                        "if (n < 2) return false; for (let i = 2; i * i <= n; i++) if (n % i === 0) return false; return true;"), 1);

        saveEx(tFn, "n2", "Fibonacci", 3, "fib",
                "fib(n) regresa el n-ésimo número de Fibonacci con fib(0)=0 y fib(1)=1.",
                "function fib(n) {\n  \n}\n",
                "[[[0],0],[[1],1],[[7],13],[[20],6765]]",
                List.of("Cada término es la suma de los dos anteriores.",
                        "Guarda los dos últimos valores en variables y avanza n veces.",
                        "let a = 0, b = 1; for (let i = 0; i < n; i++) { [a, b] = [b, a + b]; } return a;"), 2);

        saveEx(tFn, "n3", "Palíndromo", 3, "esPalindromo",
                "esPalindromo(texto) regresa true si se lee igual al derecho y al revés, ignorando espacios y mayúsculas.",
                "function esPalindromo(texto) {\n  \n}\n",
                "[[[\"oso\"],true],[[\"Anita lava la tina\"],true],[[\"hola\"],false],[[\"\"],true]]",
                List.of("Primero normaliza: quita espacios y pasa a minúsculas.",
                        "Compara el texto con su versión invertida, o compara extremos hacia el centro.",
                        "const t = texto.toLowerCase().split(\" \").join(\"\"); return t === t.split(\"\").reverse().join(\"\");"), 3);
    }

    private void saveEx(
            Topic topic,
            String slug,
            String title,
            int difficulty,
            String fnName,
            String prompt,
            String starterCode,
            String casesJson,
            List<String> hints,
            int orderIndex
    ) throws Exception {
        Exercise ex = new Exercise();
        ex.setTopic(topic);
        ex.setSlug(slug);
        ex.setTitle(title);
        ex.setDifficulty(difficulty);
        ex.setFnName(fnName);
        ex.setPrompt(prompt);
        ex.setStarterCode(starterCode);
        ex.setCasesJson(casesJson);
        ex.setHintsJson(objectMapper.writeValueAsString(hints));
        ex.setOrderIndex(orderIndex);
        exerciseRepository.save(ex);
    }
}
