package com.fixflow.customer.config;

import jakarta.servlet.http.HttpServletRequest; import jakarta.servlet.http.HttpServletResponse; import org.springframework.context.annotation.Configuration; import org.springframework.web.servlet.HandlerInterceptor; import org.springframework.web.servlet.config.annotation.InterceptorRegistry; import org.springframework.web.servlet.config.annotation.WebMvcConfigurer; import java.nio.charset.StandardCharsets; import java.security.MessageDigest;
@Configuration public class GatewayAuthConfiguration implements WebMvcConfigurer {
 private static final String GATEWAY=System.getenv().getOrDefault("FIXFLOW_GATEWAY_KEY",""); private static final String INTERNAL=System.getenv().getOrDefault("FIXFLOW_INTERNAL_KEY","");
 @Override public void addInterceptors(InterceptorRegistry registry){registry.addInterceptor(new HandlerInterceptor(){@Override public boolean preHandle(HttpServletRequest req,HttpServletResponse res,Object handler)throws java.io.IOException{
  String path=req.getRequestURI();if("OPTIONS".equalsIgnoreCase(req.getMethod())||path.startsWith("/actuator/"))return true;
  if(path.equals("/service-customer/auth/login")||path.equals("/service-customer/auth/register"))return true;
  if(matches(req.getHeader("X-Gateway-Key"),GATEWAY)||matches(req.getHeader("X-Internal-Key"),INTERNAL))return true;
  res.setStatus(401);res.setContentType("application/json;charset=UTF-8");res.getWriter().write("{\"code\":40101,\"message\":\"Requests must pass through the authenticated API gateway.\",\"data\":null}");return false;
 }}).addPathPatterns("/**");}
 private boolean matches(String supplied,String expected){return supplied!=null&&!expected.isBlank()&&MessageDigest.isEqual(expected.getBytes(StandardCharsets.UTF_8),supplied.getBytes(StandardCharsets.UTF_8));}
}
