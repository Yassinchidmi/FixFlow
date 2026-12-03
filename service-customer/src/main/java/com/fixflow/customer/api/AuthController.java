package com.fixflow.customer.api;

import com.baomidou.mybatisplus.core.conditions.query.QueryWrapper;
import com.fixflow.common.api.ApiResponse;
import com.fixflow.common.api.BusinessException;
import com.fixflow.common.dto.Contracts.*;
import com.fixflow.common.security.InternalAccess;
import com.fixflow.common.security.JwtTokens;
import com.fixflow.customer.mapper.CustomerAccountMapper;
import com.fixflow.customer.mapper.CustomerAddressMapper;
import com.fixflow.customer.model.CustomerAccount;
import com.fixflow.customer.model.CustomerAddress;
import com.fixflow.customer.service.CustomerService;
import jakarta.validation.Valid;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;
import org.springframework.web.bind.annotation.*;
import java.math.BigDecimal;
import java.util.Map;

@RestController
@RequestMapping("/service-customer/auth")
public class AuthController {
    private final CustomerService service; private final CustomerAccountMapper accounts; private final CustomerAddressMapper addresses;
    private final BCryptPasswordEncoder encoder = new BCryptPasswordEncoder();
    @Value("${fixflow.jwt.secret}") private String jwtSecret;
    public AuthController(CustomerService service, CustomerAccountMapper accounts, CustomerAddressMapper addresses) { this.service=service; this.accounts=accounts; this.addresses=addresses; }
    @PostMapping("/login") public ApiResponse<LoginResult> login(@RequestBody LoginRequest request) {
        if(request==null||request.phone()==null||request.password()==null)throw new BusinessException(40001,"Phone and password are required.");
        CustomerAccount a=accounts.byPhone(request.phone());
        if(a==null || !encoder.matches(request.password(),a.getPasswordHash())) throw new BusinessException(40101,"Phone number or password is incorrect.");
        String token=JwtTokens.issue(jwtSecret,a.getId(),a.getRole(),a.getFullName(),7200);
        return ApiResponse.ok(new LoginResult(token,7200,service.accountView(a)));
    }
    @org.springframework.transaction.annotation.Transactional
    @PostMapping("/register") public ApiResponse<LoginResult> register(@Valid @RequestBody RegisterRequest request) {
        if(request==null||request.phone()==null||!request.phone().matches("[0-9]{8,15}")||request.password()==null||request.password().length()<8||request.password().length()>72||request.fullName()==null||request.fullName().isBlank()||request.fullName().length()>120||request.addressLine()==null||request.addressLine().isBlank()||request.addressLine().length()>240||request.postcode()==null||!request.postcode().matches("[0-9]{6}")||!java.util.Set.of("Zone A","Zone B").contains(request.zoneCode()==null?"":request.zoneCode()))throw new BusinessException(40001,"Enter a name, 8–15 digit phone, 8–72 character password, six-digit postcode, supported zone and address.");
        if(accounts.byPhone(request.phone())!=null) throw new BusinessException(40910,"An account already uses this phone number.");
        CustomerAccount a=new CustomerAccount(); a.setPhone(request.phone()); a.setPasswordHash(encoder.encode(request.password())); a.setFullName(request.fullName()); a.setRole("CUSTOMER"); a.setBalance(BigDecimal.ZERO); a.setHeldBalance(BigDecimal.ZERO); a.setCreatedAt(java.time.LocalDateTime.now()); accounts.insert(a);
        CustomerAddress address=new CustomerAddress(); address.setAccountId(a.getId()); address.setPostcode(request.postcode()); address.setZoneCode(request.zoneCode()); address.setLine(request.addressLine()); address.setContactName(request.fullName()); address.setContactPhone(request.phone()); addresses.insert(address);
        String token=JwtTokens.issue(jwtSecret,a.getId(),a.getRole(),a.getFullName(),7200);
        return ApiResponse.ok("Account created",new LoginResult(token,7200,service.accountView(a)));
    }
    @PostMapping("/hold") public ApiResponse<HoldView> hold(@RequestHeader(value="X-Internal-Key",required=false) String key,@RequestBody HoldCommand command) { InternalAccess.require(key); return ApiResponse.ok(service.hold(command)); }
    @GetMapping("/hold/{accountId}/{ticketId}") public ApiResponse<HoldView> holdStatus(@RequestHeader(value="X-Internal-Key",required=false) String key,@PathVariable long accountId,@PathVariable long ticketId) { InternalAccess.require(key); return ApiResponse.ok(service.holdStatus(accountId,ticketId)); }
    @PostMapping("/confirm") public ApiResponse<HoldView> confirm(@RequestHeader(value="X-Internal-Key",required=false) String key,@RequestBody HoldCommand command) { InternalAccess.require(key); return ApiResponse.ok(service.confirm(command)); }
    @PostMapping("/capture") public ApiResponse<HoldView> capture(@RequestHeader(value="X-Internal-Key",required=false) String key,@RequestBody CaptureCommand command) { InternalAccess.require(key); return ApiResponse.ok(service.capture(command)); }
    @PostMapping("/release") public ApiResponse<HoldView> release(@RequestHeader(value="X-Internal-Key",required=false) String key,@RequestBody ReleaseCommand command) { InternalAccess.require(key); return ApiResponse.ok(service.release(command)); }
    @PostMapping("/credit") public ApiResponse<HoldView> credit(@RequestHeader(value="X-Internal-Key",required=false) String key,@RequestBody CreditCommand command) { InternalAccess.require(key); return ApiResponse.ok(service.credit(command)); }
    @GetMapping("/ledger/{accountId}") public ApiResponse<Map<String,Object>> ledger(@PathVariable long accountId,@RequestHeader(value="X-Internal-Key",required=false) String key,@RequestHeader(value="X-Account-Id",required=false) String caller,@RequestHeader(value="X-Role",required=false) String role) {
        if(key!=null && !key.isBlank()) InternalAccess.require(key); else if(!Long.toString(accountId).equals(caller) && !"DISPATCHER".equals(role) && !"ADMIN".equals(role)) throw new BusinessException(40301,"You cannot view this account ledger.");
        return ApiResponse.ok(service.ledger(accountId));
    }
}


