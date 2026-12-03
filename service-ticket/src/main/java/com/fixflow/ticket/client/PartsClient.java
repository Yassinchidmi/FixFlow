package com.fixflow.ticket.client;
import com.fixflow.common.api.ApiResponse; import com.fixflow.common.dto.Contracts.*; import org.springframework.cloud.openfeign.FeignClient; import org.springframework.web.bind.annotation.*; import java.util.Map;
@FeignClient(name="service-parts") public interface PartsClient {
 @PostMapping("/service-parts/parts/release-ticket/{id}") ApiResponse<Integer> releaseTicket(@PathVariable("id") long id);
 @GetMapping("/service-parts/parts/quote/{code}") ApiResponse<PartQuote> quote(@PathVariable("code") String code);
 @GetMapping("/service-parts/parts/stock/{code}") ApiResponse<Map<String,Object>> stock(@PathVariable("code") String code);
 @PostMapping("/service-parts/parts/reserve") ApiResponse<ReservationView> reserve(@RequestBody ReservationCommand command);
 @PostMapping("/service-parts/parts/confirm") ApiResponse<ReservationView> confirm(@RequestBody ReservationAction action);
 @PostMapping("/service-parts/parts/release") ApiResponse<ReservationView> release(@RequestBody ReservationAction action);
 @PostMapping("/service-parts/parts/consume") ApiResponse<ReservationView> consume(@RequestBody ReservationAction action);
}
