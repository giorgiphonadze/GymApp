package com.gymcrm.workload.controller;

import com.gymcrm.workload.dto.WorkloadSummaryResponse;
import com.gymcrm.workload.exception.GlobalExceptionHandler;
import com.gymcrm.workload.exception.TrainerNotFoundException;
import com.gymcrm.workload.logging.TransactionContext;
import com.gymcrm.workload.service.TrainerWorkloadService;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.WebMvcTest;
import org.springframework.boot.test.mock.mockito.MockBean;
import org.springframework.context.annotation.Import;
import org.springframework.dao.DataAccessResourceFailureException;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MockMvc;

import java.util.List;
import java.util.Map;

import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.header;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@WebMvcTest(TrainerWorkloadController.class)
@Import(GlobalExceptionHandler.class)
class TrainerWorkloadControllerTest {
    private static final WorkloadSummaryResponse SUMMARY =
            new WorkloadSummaryResponse("Jane.Doe", "Jane", "Doe", true, Map.of(2026, Map.of(3, 60L)));

    @Autowired
    private MockMvc mockMvc;
    @MockBean
    private TrainerWorkloadService service;

    @Test
    void summaryIsReturned() throws Exception {
        when(service.getSummary("Jane.Doe")).thenReturn(SUMMARY);

        mockMvc.perform(get("/api/trainer-workloads/Jane.Doe"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.minutesByYearAndMonth.2026.3").value(60));
    }

    @Test
    void transactionIdIsEchoedBack() throws Exception {
        when(service.getSummary("Jane.Doe")).thenReturn(SUMMARY);

        mockMvc.perform(get("/api/trainer-workloads/Jane.Doe").header(TransactionContext.HTTP_HEADER, "tx-1"))
                .andExpect(header().string(TransactionContext.HTTP_HEADER, "tx-1"));
    }

    @Test
    void unknownTrainerIsNotFound() throws Exception {
        when(service.getSummary("nobody")).thenThrow(new TrainerNotFoundException("nobody"));

        mockMvc.perform(get("/api/trainer-workloads/nobody")).andExpect(status().isNotFound());
    }

    @Test
    void workloadsAreSearchedByFirstAndLastName() throws Exception {
        when(service.findByFullName("Jane", "Doe")).thenReturn(List.of(SUMMARY));

        mockMvc.perform(get("/api/trainer-workloads").param("firstName", "Jane").param("lastName", "Doe"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$[0].trainerUsername").value("Jane.Doe"));
    }

    @Test
    void searchWithoutLastNameIsRejected() throws Exception {
        mockMvc.perform(get("/api/trainer-workloads").param("firstName", "Jane"))
                .andExpect(status().isBadRequest());
    }

    @Test
    void searchWithBlankNameIsRejected() throws Exception {
        mockMvc.perform(get("/api/trainer-workloads").param("firstName", " ").param("lastName", "Doe"))
                .andExpect(status().isBadRequest());
    }

    @Test
    void workloadCanNoLongerBeUpdatedOverRest() throws Exception {
        mockMvc.perform(post("/api/trainer-workloads").contentType(MediaType.APPLICATION_JSON).content("{}"))
                .andExpect(status().isMethodNotAllowed());
    }

    @Test
    void storageOutageIsReportedAsServiceUnavailable() throws Exception {
        when(service.getSummary("Jane.Doe")).thenThrow(new DataAccessResourceFailureException("mongo down"));

        mockMvc.perform(get("/api/trainer-workloads/Jane.Doe"))
                .andExpect(status().isServiceUnavailable());
    }

    @Test
    void unexpectedFailureIsMaskedAsGenericError() throws Exception {
        when(service.getSummary("Jane.Doe")).thenThrow(new NullPointerException());

        mockMvc.perform(get("/api/trainer-workloads/Jane.Doe"))
                .andExpect(status().isInternalServerError());
    }
}
