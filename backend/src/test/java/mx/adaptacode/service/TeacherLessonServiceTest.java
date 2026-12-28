package mx.adaptacode.service;

import com.fasterxml.jackson.databind.ObjectMapper;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.*;

class TeacherLessonServiceTest {

    @Test
    void keepsOnlyUsableQuestionsFromTheModel() {
        String reply = """
                Aquí tienes: {"questions":[
                 {"type":"MULTIPLE_CHOICE","prompt":"¿Cuál declara?","options":["let","if"],"answer":"let","explanation":"let declara."},
                 {"type":"MULTIPLE_CHOICE","prompt":"Mala","options":["a","b"],"answer":"c","explanation":"x"},
                 {"type":"FILL_BLANK","prompt":"Sin hueco","codeSnippet":"x = 1;","options":["a","b"],"answer":"a","explanation":"x"},
                 {"type":"ORDER_LINES","prompt":"Ordena","lines":["let a = 1;","a++;"],"explanation":"x"},
                 {"type":"OTRO","prompt":"x"}
                ]}
                """;
        assertEquals(2, TeacherLessonService.parseQuestions(new ObjectMapper(), reply).size());
        assertTrue(TeacherLessonService.parseQuestions(new ObjectMapper(), "sin json").isEmpty());
    }

    @Test
    void acceptsOnlyYoutubeLinks() {
        assertNull(TeacherLessonService.cleanVideo("  "));
        assertEquals("https://youtu.be/aqz-KE-bpKQ", TeacherLessonService.cleanVideo(" https://youtu.be/aqz-KE-bpKQ "));
        assertNotNull(TeacherLessonService.cleanVideo("https://www.youtube.com/watch?v=aqz-KE-bpKQ&t=5s"));
        assertThrows(mx.adaptacode.exception.ApiException.class,
                () -> TeacherLessonService.cleanVideo("https://ejemplo.com/watch?v=aqz-KE-bpKQ"));
    }
}
