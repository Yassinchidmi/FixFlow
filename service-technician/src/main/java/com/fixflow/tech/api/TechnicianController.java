package com.fixflow.tech.api;

import com.fixflow.common.api.ApiResponse; import com.fixflow.common.security.InternalAccess; import com.fixflow.common.dto.Contracts.*; import com.fixflow.tech.service.TechnicianService;
import org.springframework.web.bind.annotation.*; import java.time.LocalDate; import java.util.List; import java.util.Map;
@RestController @RequestMapping("/service-tech/tech") public class TechnicianController {
 private final TechnicianService service; public TechnicianController(TechnicianService service){this.service=service;}
 @GetMapping("/candidates") public ApiResponse<List<CandidateView>> candidates(@RequestParam String zoneCode,@RequestParam String category,@RequestParam LocalDate date){return ApiResponse.ok(service.candidates(new CandidateQuery(zoneCode,category,date)));}
 @GetMapping("/slots/{date}") public ApiResponse<List<SlotView>> board(@PathVariable LocalDate date){return ApiResponse.ok(service.board(date));}
 @GetMapping("/{id}") public ApiResponse<TechnicianView> technician(@PathVariable long id){return ApiResponse.ok(service.getTechnician(id));}
 @GetMapping("/lb/port") public ApiResponse<Map<String,String>> port(){return ApiResponse.ok(Map.of("service","service-technician","port",service.port()));}
 @PostMapping("/slots/lock") public ApiResponse<SlotLockResult> lock(@RequestHeader(value="X-Internal-Key",required=false) String key,@RequestBody SlotLockCommand request){InternalAccess.require(key);return ApiResponse.ok(service.lock(request));}
 @PostMapping("/slots/confirm") public ApiResponse<SlotView> confirm(@RequestHeader(value="X-Internal-Key",required=false) String key,@RequestBody SlotConfirmCommand request){InternalAccess.require(key);return ApiResponse.ok(service.confirm(request));}
 @PostMapping("/slots/release") public ApiResponse<SlotView> release(@RequestHeader(value="X-Internal-Key",required=false) String key,@RequestBody SlotReleaseCommand request){InternalAccess.require(key);return ApiResponse.ok(service.release(request));}
 @GetMapping public ApiResponse<List<TechnicianView>> all(){return ApiResponse.ok(service.allTechnicians());}
}
