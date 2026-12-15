package com.gymcrm.workload.component.steps;

import com.gymcrm.workload.dto.WorkloadUpdateRequest;
import com.gymcrm.workload.model.ActionType;
import io.cucumber.java.DataTableType;

import java.time.LocalDate;
import java.util.Map;
import java.util.Optional;

public class DataTableTypes {

    @DataTableType
    public WorkloadUpdateRequest workloadUpdate(Map<String, String> row) {
        return new WorkloadUpdateRequest(
                row.get("trainer"),
                row.get("firstName"),
                row.get("lastName"),
                Boolean.parseBoolean(row.get("active")),
                Optional.ofNullable(row.get("date")).map(LocalDate::parse).orElse(null),
                Optional.ofNullable(row.get("minutes")).map(Long::parseLong).orElse(0L),
                Optional.ofNullable(row.get("action")).map(ActionType::valueOf).orElse(null));
    }
}
