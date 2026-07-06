package com.airline.ticketing.web;

import com.airline.ticketing.dto.CreateScheduleRequest;
import com.airline.ticketing.dto.ScheduleResponse;
import com.airline.ticketing.service.ScheduleService;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

/** Back-office APIs for defining flight schedules. */
@RestController
@RequestMapping("/api/admin/schedules")
public class AdminScheduleController {

    private final ScheduleService scheduleService;

    public AdminScheduleController(ScheduleService scheduleService) {
        this.scheduleService = scheduleService;
    }

    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    public ScheduleResponse create(@Valid @RequestBody CreateScheduleRequest request) {
        return ScheduleResponse.from(scheduleService.createSchedule(request));
    }

    @GetMapping
    public List<ScheduleResponse> list() {
        return ScheduleResponse.from(scheduleService.listSchedules());
    }

    @GetMapping("/{id}")
    public ResponseEntity<ScheduleResponse> get(@PathVariable Long id) {
        return ResponseEntity.ok(ScheduleResponse.from(scheduleService.getSchedule(id)));
    }
}
