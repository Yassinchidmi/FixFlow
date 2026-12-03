package com.fixflow.tech.api;

import com.fixflow.common.api.ApiResponse; import com.fixflow.common.security.InternalAccess; import com.fixflow.common.dto.Contracts.*; import com.fixflow.tech.service.TechnicianService;
import org.springframework.web.bind.annotation.*; import java.time.LocalDate; import java.util.List; import java.util.Map;
@RestController @RequestMapping("/service-tech/tech") public class TechnicianController {
 @PutMapping("/{id}/skills") public ApiResponse<TechnicianView> skills(@PathVariable long id,@RequestHeader("X-Role") String role,@RequestBody SkillsRequest request){if(!"ADMIN".equals(role))throw new com.fixflow.common.api.BusinessException(40301,"Only administrators can maintain technician skills.");return ApiResponse.ok(service.updateSkills(id,request.zones(),request.certifications()));}
 public record SkillsRequest(List<String> zones,List<String> certifications) {}
 private final TechnicianService service; public TechnicianController(TechnicianService service){this.service=service;}
 @GetMapping("/candidates") public ApiResponse<List<CandidateView>> candidates(@RequestParam String zoneCode,@RequestParam String category,@RequestParam @org.springframework.format.annotation.DateTimeFormat(iso=org.springframework.format.annotation.DateTimeFormat.ISO.DATE) LocalDate date){return ApiResponse.ok(service.candidates(new CandidateQuery(zoneCode,category,date)));}
 @GetMapping("/slots/{date}") public ApiResponse<List<SlotView>> board(@PathVariable @org.springframework.format.annotation.DateTimeFormat(iso=org.springframework.format.annotation.DateTimeFormat.ISO.DATE) LocalDate date){return ApiResponse.ok(service.board(date));}
 @GetMapping("/{id}") public ApiResponse<TechnicianView> technician(@PathVariable long id){return ApiResponse.ok(service.getTechnician(id));}
 @GetMapping("/lb/port") public ApiResponse<Map<String,String>> port(){return ApiResponse.ok(Map.of("service","service-technician","port",service.port()));}
 @PostMapping("/slots/lock") public ApiResponse<SlotLockResult> lock(@RequestHeader(value="X-Internal-Key",required=false) String key,@RequestBody SlotLockCommand request){InternalAccess.require(key);return ApiResponse.ok(service.lock(request));}
 @PostMapping("/slots/confirm") public ApiResponse<SlotView> confirm(@RequestHeader(value="X-Internal-Key",required=false) String key,@RequestBody SlotConfirmCommand request){InternalAccess.require(key);return ApiResponse.ok(service.confirm(request));}
 @PostMapping("/slots/release") public ApiResponse<SlotView> release(@RequestHeader(value="X-Internal-Key",required=false) String key,@RequestBody SlotReleaseCommand request){InternalAccess.require(key);return ApiResponse.ok(service.release(request));}
 @PostMapping("/slots/release-ticket/{id}") public ApiResponse<Integer> releaseTicket(@PathVariable long id,@RequestHeader(value="X-Internal-Key",required=false) String key){InternalAccess.require(key);return ApiResponse.ok(service.releaseTicket(id));}
 @GetMapping public ApiResponse<List<TechnicianView>> all(){return ApiResponse.ok(service.allTechnicians());}
}
