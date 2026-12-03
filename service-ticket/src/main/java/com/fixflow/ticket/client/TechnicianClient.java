package com.fixflow.ticket.client;
import com.fixflow.common.api.ApiResponse; import com.fixflow.common.dto.Contracts.*; import org.springframework.cloud.openfeign.FeignClient; import org.springframework.web.bind.annotation.*; import java.time.LocalDate; import java.util.List; import java.util.Map;
@FeignClient(name="service-technician") public interface TechnicianClient {
 @PostMapping("/service-tech/tech/slots/release-ticket/{id}") ApiResponse<Integer> releaseTicket(@PathVariable("id") long id);
 @GetMapping("/service-tech/tech/candidates") ApiResponse<List<CandidateView>> candidates(@RequestParam("zoneCode") String zone,@RequestParam("category") String category,@RequestParam("date") @org.springframework.format.annotation.DateTimeFormat(iso=org.springframework.format.annotation.DateTimeFormat.ISO.DATE) LocalDate date);
 @GetMapping("/service-tech/tech/{id}") ApiResponse<TechnicianView> technician(@PathVariable("id") long id);
 @GetMapping("/service-tech/tech/slots/{date}") ApiResponse<List<SlotView>> slots(@PathVariable("date") @org.springframework.format.annotation.DateTimeFormat(iso=org.springframework.format.annotation.DateTimeFormat.ISO.DATE) LocalDate date);
 @GetMapping("/service-tech/tech/lb/port") ApiResponse<Map<String,String>> port();
 @PostMapping("/service-tech/tech/slots/lock") ApiResponse<SlotLockResult> lock(@RequestBody SlotLockCommand command);
 @PostMapping("/service-tech/tech/slots/confirm") ApiResponse<SlotView> confirm(@RequestBody SlotConfirmCommand command);
 @PostMapping("/service-tech/tech/slots/release") ApiResponse<SlotView> release(@RequestBody SlotReleaseCommand command);
}
