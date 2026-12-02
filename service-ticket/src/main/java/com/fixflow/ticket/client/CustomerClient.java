package com.fixflow.ticket.client;
import com.fixflow.common.api.ApiResponse; import com.fixflow.common.dto.Contracts.*; import org.springframework.cloud.openfeign.FeignClient; import org.springframework.web.bind.annotation.*; import java.util.List; import java.util.Map;
@FeignClient(name="service-customer") public interface CustomerClient {
 @GetMapping("/service-customer/customer/{id}") ApiResponse<AccountView> profile(@PathVariable("id") long id);
 @GetMapping("/service-customer/customer/{id}/appliances") ApiResponse<List<ApplianceView>> appliances(@PathVariable("id") long id);
 @PostMapping("/service-customer/auth/hold") ApiResponse<HoldView> hold(@RequestBody HoldCommand command);
 @PostMapping("/service-customer/auth/confirm") ApiResponse<HoldView> confirm(@RequestBody HoldCommand command);
 @PostMapping("/service-customer/auth/capture") ApiResponse<HoldView> capture(@RequestBody CaptureCommand command);
 @PostMapping("/service-customer/auth/release") ApiResponse<HoldView> release(@RequestBody ReleaseCommand command);
 @PostMapping("/service-customer/auth/credit") ApiResponse<HoldView> credit(@RequestBody CreditCommand command);
 @GetMapping("/service-customer/auth/hold/{accountId}/{ticketId}") ApiResponse<HoldView> holdStatus(@PathVariable("accountId") long accountId,@PathVariable("ticketId") long ticketId);
}
