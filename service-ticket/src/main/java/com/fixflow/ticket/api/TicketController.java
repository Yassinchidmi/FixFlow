package com.fixflow.ticket.api;

import com.fixflow.common.api.ApiResponse; import com.fixflow.common.dto.Contracts.*; import com.fixflow.ticket.service.TicketService;
import org.springframework.web.bind.annotation.*; import java.time.LocalDate; import java.util.List; import java.util.Map;
@RestController @RequestMapping("/service-ticket/tickets") public class TicketController {
 private final TicketService service; public TicketController(TicketService service){this.service=service;}
 @GetMapping("/preview") public ApiResponse<Map<String,Object>> preview(@RequestParam long applianceId,@RequestParam(required=false) LocalDate date,@RequestParam(required=false) String priority,@RequestParam(required=false) String partCode,@RequestHeader("X-Account-Id") long accountId){return ApiResponse.ok(service.previewAsCustomer(applianceId,accountId,date,priority,partCode));}
 @PostMapping public ApiResponse<TicketCreated> book(@RequestBody BookingRequest request,@RequestHeader("X-Account-Id") long accountId,@RequestHeader("X-Role") String role){return ApiResponse.ok(service.createBooking(request,accountId,role));}
 @GetMapping public ApiResponse<List<TicketRow>> list(@RequestParam(required=false) String state,@RequestParam(required=false) String search,@RequestHeader("X-Account-Id") long accountId,@RequestHeader("X-Role") String role){return ApiResponse.ok(service.list(state,search,accountId,role));}
 @GetMapping("/exceptions") public ApiResponse<List<TicketRow>> exceptions(@RequestHeader("X-Account-Id") long accountId,@RequestHeader("X-Role") String role){return ApiResponse.ok(service.exceptions(accountId,role));}
 @GetMapping("/degrade/{fail}") public ApiResponse<GovernanceProbe> degrade(@PathVariable boolean fail){return ApiResponse.ok(service.degrade(fail));}
 @GetMapping("/governance/lb/{count}") public ApiResponse<GovernanceProbe> lb(@PathVariable int count){return ApiResponse.ok(service.lbProbe(count));}
 @GetMapping("/{id}") public ApiResponse<TicketDetail> detail(@PathVariable long id,@RequestHeader("X-Account-Id") long accountId,@RequestHeader("X-Role") String role){return ApiResponse.ok(service.detail(id,accountId,role));}
 @PostMapping("/{id}/dispatch") public ApiResponse<TicketRow> dispatch(@PathVariable long id,@RequestHeader("X-Account-Id") long accountId,@RequestHeader("X-Role") String role){return ApiResponse.ok(service.dispatch(id,accountId,role));}
 @PostMapping("/{id}/check-in") public ApiResponse<TicketRow> checkIn(@PathVariable long id,@RequestHeader("X-Account-Id") long accountId,@RequestHeader("X-Role") String role){return ApiResponse.ok(service.checkIn(id,accountId,role));}
 @PostMapping("/{id}/quote") public ApiResponse<TicketDetail> quote(@PathVariable long id,@RequestBody DiagnosisRequest request,@RequestHeader("X-Account-Id") long accountId,@RequestHeader("X-Role") String role){return ApiResponse.ok(service.diagnose(id,request,accountId,role));}
 @PostMapping("/{id}/approve") public ApiResponse<TicketDetail> approve(@PathVariable long id,@RequestBody ApprovalRequest request,@RequestHeader("X-Account-Id") long accountId,@RequestHeader("X-Role") String role){return ApiResponse.ok(service.approve(id,request,accountId,role));}
 @PostMapping("/{id}/start") public ApiResponse<TicketRow> start(@PathVariable long id,@RequestHeader("X-Account-Id") long accountId,@RequestHeader("X-Role") String role){return ApiResponse.ok(service.startRepair(id,accountId,role));}
 @PostMapping("/{id}/complete") public ApiResponse<TicketDetail> complete(@PathVariable long id,@RequestBody CompletionRequest request,@RequestHeader("X-Account-Id") long accountId,@RequestHeader("X-Role") String role){return ApiResponse.ok(service.complete(id,request,accountId,role));}
 @PostMapping("/{id}/close") public ApiResponse<TicketRow> close(@PathVariable long id,@RequestHeader("X-Account-Id") long accountId,@RequestHeader("X-Role") String role){return ApiResponse.ok(service.close(id,accountId,role));}
 @PostMapping("/{id}/cancel") public ApiResponse<CancellationResult> cancel(@PathVariable long id,@RequestBody(required=false) Map<String,String> body,@RequestHeader("X-Account-Id") long accountId,@RequestHeader("X-Role") String role){return ApiResponse.ok(service.cancel(id,body==null?null:body.get("reason"),accountId,role));}
 @PostMapping("/{id}/retry-booking") public ApiResponse<TicketCreated> retry(@PathVariable long id,@RequestHeader("X-Account-Id") long accountId,@RequestHeader("X-Role") String role){return ApiResponse.ok(service.retry(id,accountId,role));}
 @PostMapping("/{id}/rework") public ApiResponse<TicketCreated> rework(@PathVariable long id,@RequestHeader("X-Account-Id") long accountId,@RequestHeader("X-Role") String role){return ApiResponse.ok(service.requestRework(id,accountId,role));}
}
