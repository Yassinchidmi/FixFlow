package com.fixflow.ticket.config;
import feign.RequestInterceptor; import org.springframework.beans.factory.annotation.Value; import org.springframework.context.annotation.Bean; import org.springframework.context.annotation.Configuration;
@Configuration public class FeignConfiguration {
 @Bean RequestInterceptor internalRequestInterceptor(@Value("${FIXFLOW_INTERNAL_KEY}") String key){return template->{template.header("X-Internal-Key",key);org.springframework.web.context.request.RequestAttributes a=org.springframework.web.context.request.RequestContextHolder.getRequestAttributes();if(a instanceof org.springframework.web.context.request.ServletRequestAttributes s){String account=s.getRequest().getHeader("X-Account-Id"),role=s.getRequest().getHeader("X-Role");if(account!=null)template.header("X-Account-Id",account);if(role!=null)template.header("X-Role",role);}};}
}
