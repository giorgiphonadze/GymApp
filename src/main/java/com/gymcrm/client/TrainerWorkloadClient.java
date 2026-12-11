package com.gymcrm.client;

import com.gymcrm.dto.TrainerWorkloadRequest;
import org.springframework.cloud.openfeign.FeignClient;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;

@FeignClient(name = "${gym.workload.service-name:trainer-workload-service}",
        url = "${gym.workload.url:}",
        fallbackFactory = TrainerWorkloadClientFallbackFactory.class)
public interface TrainerWorkloadClient {

    @PostMapping("/api/trainer-workloads")
    void updateWorkload(@RequestBody TrainerWorkloadRequest request);
}

