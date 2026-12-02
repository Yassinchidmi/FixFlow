package com.fixflow.gateway.security;

import com.fasterxml.jackson.databind.ObjectMapper; import com.fixflow.common.api.ApiResponse; import com.fixflow.common.security.JwtTokens; import io.jsonwebtoken.Claims;
import org.springframework.beans.factory.annotation.Value; import org.springframework.cloud.gateway.filter.GlobalFilter; import org.springframework.core.Ordered; import org.springframework.core.io.buffer.DataBuffer; import org.springframework.http.HttpHeaders; import org.springframework.http.HttpStatus; import org.springframework.http.MediaType; import org.springframework.stereotype.Component; import reactor.core.publisher.Mono;
@Component public class JwtGatewayFilter implements GlobalFilter,Ordered {
 private final ObjectMapper mapper; @Value("${fixflow.jwt.secret}") private String jwtSecret; @Value("${FIXFLOW_GATEWAY_KEY}") private String gatewayKey;
 public JwtGatewayFilter(ObjectMapper mapper){this.mapper=mapper;}
 @Override public int getOrder(){return -100;}
 @Override public Mono<Void> filter(org.springframework.web.server.ServerWebExchange exchange,org.springframework.cloud.gateway.filter.GatewayFilterChain chain){
  var request=exchange.getRequest();String path=request.getURI().getPath();if("OPTIONS".equalsIgnoreCase(request.getMethod().name()))return chain.filter(exchange);
  if(path.equals("/service-customer/auth/login")||path.equals("/service-customer/auth/register")||path.startsWith("/actuator/"))return chain.filter(exchange.mutate().request(request.mutate().headers(h->{h.remove("X-Gateway-Key");h.remove("X-Internal-Key");h.remove("X-Account-Id");h.remove("X-Role");}).build()).build());
  String auth=request.getHeaders().getFirst(HttpHeaders.AUTHORIZATION);if(auth==null||!auth.startsWith("Bearer "))return unauthorized(exchange,"Sign in to continue.");
  try{Claims claims=JwtTokens.verify(jwtSecret,auth.substring(7));String id=claims.getSubject(),role=claims.get("role",String.class);var secured=request.mutate().headers(h->{h.remove("X-Gateway-Key");h.remove("X-Internal-Key");h.remove("X-Account-Id");h.remove("X-Role");h.remove(HttpHeaders.AUTHORIZATION);h.set("X-Account-Id",id);h.set("X-Role",role);h.set("X-Gateway-Key",gatewayKey);}).build();return chain.filter(exchange.mutate().request(secured).build());}
  catch(Exception ex){return unauthorized(exchange,"Your session expired. Sign in again.");}
 }
 private Mono<Void> unauthorized(org.springframework.web.server.ServerWebExchange exchange,String message){var response=exchange.getResponse();response.setStatusCode(HttpStatus.UNAUTHORIZED);response.getHeaders().setContentType(MediaType.APPLICATION_JSON);byte[] bytes;try{bytes=mapper.writeValueAsBytes(ApiResponse.error(40101,message));}catch(Exception ex){bytes="{\"code\":40101,\"message\":\"Sign in to continue.\",\"data\":null}".getBytes(java.nio.charset.StandardCharsets.UTF_8);}DataBuffer b=response.bufferFactory().wrap(bytes);return response.writeWith(Mono.just(b));}
}
