package mx.adaptacode.service;

import com.fasterxml.jackson.databind.ObjectMapper;
import mx.adaptacode.config.AppProperties;
import mx.adaptacode.dto.ExerciseDtos.CaseResultDto;
import mx.adaptacode.dto.ExerciseDtos.FatalErrorDto;
import mx.adaptacode.dto.ExerciseDtos.SubmitAttemptRequest;
import mx.adaptacode.entity.Exercise;
import org.junit.jupiter.api.Test;

import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

class TutorServiceTest {

    private final TutorService tutorService = new TutorService(
            null, null, null, null, null, null, null,
            new AppProperties(false, null, null, null),
            new ObjectMapper()
    );

    @Test
    void classifiesTimeoutAndMissingReturn() {
        var timeoutReq = new SubmitAttemptRequest("while(true){}", 2000, true, null, List.of(), List.of());
        assertEquals("bucle", tutorService.classifyError(timeoutReq));

        var missingReturnReq = new SubmitAttemptRequest(
                "function esPar(n){ n % 2 === 0; }",
                5, false, null, List.of(),
                List.of(new CaseResultDto(List.of(4), true, null, false, true, null, null))
        );
        assertEquals("falta return", tutorService.classifyError(missingReturnReq));

        Exercise ex = new Exercise();
        ex.setFnName("esPar");
        assertTrue(tutorService.diagnoseAttempt(ex, missingReturnReq).contains("return"));
    }

    @Test
    void classifiesNoFnFatalError() {
        var noFnReq = new SubmitAttemptRequest(
                "function otra(){}",
                2, false, new FatalErrorDto("NoFn", "area"), List.of(), List.of()
        );
        assertEquals("nombre de función", tutorService.classifyError(noFnReq));
    }
}
