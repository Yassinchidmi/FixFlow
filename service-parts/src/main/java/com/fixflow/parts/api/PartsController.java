package com.fixflow.parts.api;

import com.alibaba.nacos.api.NacosFactory;
import com.alibaba.nacos.api.config.ConfigService;
import com.fixflow.common.api.ApiResponse;
import com.fixflow.common.api.BusinessException;
import com.fixflow.common.dto.Contracts.*;
import com.fixflow.common.security.InternalAccess;
import com.fixflow.parts.service.PartsService;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.cache.Cache;
import org.springframework.cache.CacheManager;
import org.springframework.web.bind.annotation.*;

import java.math.BigDecimal;
import java.util.Map;
import java.util.Properties;

@RestController
@RequestMapping("/service-parts")
public class PartsController {
    private final PartsService service;
    private final CacheManager cacheManager;
    @Value("${NACOS_SERVER_ADDR:127.0.0.1:8848}") private String nacosAddress;

    public PartsController(PartsService service, CacheManager cacheManager) {
        this.service = service;
        this.cacheManager = cacheManager;
    }

    @PostMapping("/parts/release-ticket/{id}") public ApiResponse<Integer> releaseTicket(@PathVariable long id,@RequestHeader(value="X-Internal-Key",required=false) String key){InternalAccess.require(key);return ApiResponse.ok(service.releaseTicket(id));}
    @GetMapping("/parts") public ApiResponse<java.util.List<PartQuote>> catalog(){return ApiResponse.ok(service.catalog());}

    @PostMapping("/admin/stock/{code}") public ApiResponse<Map<String,Object>> replenish(@PathVariable String code,@RequestHeader("X-Role") String role,@RequestBody Map<String,Integer> body){if(!java.util.Set.of("ADMIN","DISPATCHER").contains(role))throw new BusinessException(40301,"Only operations staff can receive stock.");return ApiResponse.ok(service.replenish(code,body.getOrDefault("quantity",0)));}

    @PutMapping("/admin/catalog/{code}") public ApiResponse<PartQuote> price(@PathVariable String code,@RequestHeader("X-Role") String role,@RequestBody Map<String,BigDecimal> body){if(!"ADMIN".equals(role))throw new BusinessException(40301,"Only administrators can maintain prices.");service.updatePrice(code,body.get("basePrice"));Cache cache=cacheManager.getCache("part-pricing");if(cache!=null)cache.clear();return ApiResponse.ok(service.quote(code));}

    @GetMapping("/parts/quote/{code}")
    public ApiResponse<PartQuote> quote(@PathVariable String code) {
        Cache cache = cacheManager.getCache("part-pricing");
        boolean hit = cache != null && cache.get(code + ":" + service.currentMarkup()) != null;
        PartQuote quote = service.quote(code);
        org.slf4j.LoggerFactory.getLogger(getClass()).info("PART_QUOTE_CACHE code={} hit={}", code, hit);
        return ApiResponse.ok(quote);
    }

    @GetMapping("/parts/cache/probe/{code}")
    public ApiResponse<Map<String,Object>> cacheProbe(@PathVariable String code) {
        Cache cache = cacheManager.getCache("part-pricing");
        BigDecimal markup = service.currentMarkup();
        boolean wasCached = cache != null && cache.get(code + ":" + markup) != null;
        service.quote(code);
        service.quote(code);
        return ApiResponse.ok(Map.of("partCode", code, "cacheHitBeforeProbe", wasCached, "ttlSeconds", 60));
    }

    @GetMapping("/parts/stock/{code}")
    public ApiResponse<Map<String,Object>> stock(@PathVariable String code) {
        return ApiResponse.ok(service.stock(code));
    }

    @PostMapping("/parts/reserve")
    public ApiResponse<ReservationView> reserve(@RequestHeader(value="X-Internal-Key", required=false) String key, @RequestBody ReservationCommand command) {
        InternalAccess.require(key);
        return ApiResponse.ok(service.reserve(command));
    }

    @PostMapping("/parts/confirm")
    public ApiResponse<ReservationView> confirm(@RequestHeader(value="X-Internal-Key", required=false) String key, @RequestBody ReservationAction action) {
        InternalAccess.require(key);
        return ApiResponse.ok(service.confirm(action));
    }

    @PostMapping("/parts/release")
    public ApiResponse<ReservationView> release(@RequestHeader(value="X-Internal-Key", required=false) String key, @RequestBody ReservationAction action) {
        InternalAccess.require(key);
        return ApiResponse.ok(service.release(action));
    }

    @PostMapping("/parts/consume")
    public ApiResponse<ReservationView> consume(@RequestHeader(value="X-Internal-Key", required=false) String key, @RequestBody ReservationAction action) {
        InternalAccess.require(key);
        return ApiResponse.ok(service.consume(action));
    }

    @PutMapping("/admin/markup")
    public ApiResponse<Map<String,Object>> updateMarkup(@RequestHeader(value="X-Role", required=false) String role, @RequestBody MarkupCommand command) {
        if (!"ADMIN".equals(role)) throw new BusinessException(40301, "Only an operations administrator can change part markup.");
        if (command.markupPercent() == null || command.markupPercent().compareTo(BigDecimal.ZERO) < 0 || command.markupPercent().compareTo(new BigDecimal("100")) > 0)
            throw new BusinessException(40001, "Markup must be between 0 and 100 percent.");
        try {
            Properties properties = new Properties();
            properties.put("serverAddr", nacosAddress);
            ConfigService config = NacosFactory.createConfigService(properties);
            String content = "fixflow.parts.markup-percent=" + command.markupPercent().stripTrailingZeros().toPlainString() + "\n";
            if (!config.publishConfig("fixflow-parts.properties", "DEFAULT_GROUP", content)) throw new IllegalStateException("Nacos did not accept the config update");
            return ApiResponse.ok("Markup published to Nacos and refreshes without a restart.", Map.of("markupPercent", command.markupPercent(), "configId", "fixflow-parts.properties"));
        } catch (Exception ex) {
            throw new BusinessException(50301, "Could not publish markup to Nacos. Confirm the registry is running.");
        }
    }
}
