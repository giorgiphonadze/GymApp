package com.gymcrm.workload.controller;

import com.gymcrm.workload.dto.WorkloadSummaryResponse;
import com.gymcrm.workload.exception.GlobalExceptionHandler;
import com.gymcrm.workload.exception.TrainerNotFoundException;
import com.gymcrm.workload.service.TrainerWorkloadService;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.WebMvcTest;
import org.springframework.boot.test.mock.mockito.MockBean;
import org.springframework.context.annotation.Import;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MockMvc;

import java.util.Map;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.doThrow;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@WebMvcTest(TrainerWorkloadController.class)
@Import(GlobalExceptionHandler.class)
class TrainerWorkloadControllerTest {

    private static final String VALID_BODY = """
            {"trainerUsername":"Jane.Doe","trainerFirstName":"Jane","trainerLastName":"Doe","isActive":true,
             "trainingDate":"2026-03-05","trainingDurationMinutes":60,"actionType":"ADD"}""";

    @Autowired
    private MockMvc mockMvc;
    @MockBean
    private TrainerWorkloadService service;

    @Test
    void validUpdateIsAccepted() throws Exception {
        mockMvc.perform(post("/api/trainer-workloads").contentType(MediaType.APPLICATION_JSON).content(VALID_BODY))
                .andExpect(status().isOk());

        verify(service).update(any());
    }

    @Test
    void invalidUpdateIsRejectedWithBadRequest() throws Exception {
        mockMvc.perform(post("/api/trainer-workloads").contentType(MediaType.APPLICATION_JSON)
                        .content("{\"trainerUsername\":\"\",\"trainingDurationMinutes\":-1}"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.trainerUsername").exists());
    }

    @Test
    void malformedJsonIsRejectedWithBadRequest() throws Exception {
        mockMvc.perform(post("/api/trainer-workloads").contentType(MediaType.APPLICATION_JSON).content("{bad"))
                .andExpect(status().isBadRequest());
    }

    @Test
    void summaryIsReturned() throws Exception {
        when(service.getSummary("Jane.Doe")).thenReturn(
                new WorkloadSummaryResponse("Jane.Doe", "Jane", "Doe", true, Map.of(2026, Map.of(3, 60L))));

        mockMvc.perform(get("/api/trainer-workloads/Jane.Doe"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.minutesByYearAndMonth.2026.3").value(60));
    }

    @Test
    void unknownTrainerIsNotFound() throws Exception {
        when(service.getSummary("nobody")).thenThrow(new TrainerNotFoundException("nobody"));

        mockMvc.perform(get("/api/trainer-workloads/nobody")).andExpect(status().isNotFound());
    }

    @Test
    void unexpectedFailureIsMaskedAsGenericError() throws Exception {
        doThrow(new NullPointerException()).when(service).update(any());

        mockMvc.perform(post("/api/trainer-workloads").contentType(MediaType.APPLICATION_JSON).content(VALID_BODY))
                .andExpect(status().isInternalServerError());
    }
}

