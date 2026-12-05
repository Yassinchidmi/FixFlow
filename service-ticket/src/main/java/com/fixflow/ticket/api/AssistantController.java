package com.fixflow.ticket.api;

import com.fixflow.common.api.ApiResponse;
import com.fixflow.ticket.service.AssistantService;
import jakarta.validation.Valid;
import jakarta.validation.constraints.*;
import org.springframework.web.bind.annotation.*;
import java.util.List;
import java.util.Map;

/** Additive, read-only endpoint behind the existing gateway authentication. */
@RestController
@RequestMapping("/service-ticket/assistant")
public class AssistantController {
    public record Message(@NotNull @Pattern(regexp="user|assistant") String role,
                          @NotBlank @Size(max=2000) String text) {}
    public record ChatRequest(@NotNull @Pattern(regexp="en|zh-CN") String language,
                              @NotEmpty @Size(max=9) List<@NotNull @Valid Message> messages) {}
    private final AssistantService service;
    public AssistantController(AssistantService service) { this.service = service; }

    @GetMapping("/status")
    public ApiResponse<Map<String, Boolean>> status(@RequestHeader("X-Role") String role) {
        service.checkRole(role);
        return ApiResponse.ok(Map.of("available", service.available()));
    }

    @PostMapping("/chat")
    public ApiResponse<Map<String, String>> chat(@Valid @RequestBody ChatRequest request,
            @RequestHeader("X-Account-Id") long accountId, @RequestHeader("X-Role") String role) {
        service.checkRole(role);
        return ApiResponse.ok(Map.of("reply", service.chat(accountId, request)));
    }
}
