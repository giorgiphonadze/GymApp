package com.gymcrm.workload.controller;

import com.gymcrm.workload.dto.WorkloadSummaryResponse;
import com.gymcrm.workload.service.TrainerWorkloadService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.responses.ApiResponse;
import io.swagger.v3.oas.annotations.responses.ApiResponses;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.constraints.NotBlank;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

@RestController
@RequestMapping("/api/trainer-workloads")
@Tag(name = "Trainer workload", description = "Monthly training workload of trainers")
public class TrainerWorkloadController {
    private static final Logger log = LoggerFactory.getLogger(TrainerWorkloadController.class);

    private final TrainerWorkloadService service;

    public TrainerWorkloadController(TrainerWorkloadService service) {
        this.service = service;
    }

    @Operation(summary = "Get monthly workload summary of a trainer")
    @ApiResponses({
            @ApiResponse(responseCode = "200", description = "Summary returned"),
            @ApiResponse(responseCode = "404", description = "Trainer has no workload")
    })
    @GetMapping("/{username}")
    public ResponseEntity<WorkloadSummaryResponse> getWorkload(@PathVariable String username) {
        log.info("REST request to get workload of trainer {}", username);
        return ResponseEntity.ok(service.getSummary(username));
    }

    @Operation(summary = "Find workload summaries of trainers by first and last name")
    @ApiResponses({
            @ApiResponse(responseCode = "200", description = "Matching summaries returned, possibly none"),
            @ApiResponse(responseCode = "400", description = "First or last name is missing")
    })
    @GetMapping
    public ResponseEntity<List<WorkloadSummaryResponse>> findByFullName(@RequestParam @NotBlank String firstName,
                                                                        @RequestParam @NotBlank String lastName) {
        log.info("REST request to find workloads of trainers named {} {}", firstName, lastName);
        return ResponseEntity.ok(service.findByFullName(firstName, lastName));
    }
}
