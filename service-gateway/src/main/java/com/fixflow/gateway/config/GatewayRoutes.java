package com.fixflow.gateway.config;
import org.springframework.cloud.gateway.route.RouteLocator; import org.springframework.cloud.gateway.route.builder.RouteLocatorBuilder; import org.springframework.context.annotation.Bean; import org.springframework.context.annotation.Configuration;
@Configuration public class GatewayRoutes {
 @Bean RouteLocator routes(RouteLocatorBuilder builder){return builder.routes()
  .route("customer",r->r.path("/service-customer/**").uri("lb://service-customer"))
  .route("technician",r->r.path("/service-tech/**").uri("lb://service-technician"))
  .route("parts",r->r.path("/service-parts/**").uri("lb://service-parts"))
  .route("ticket",r->r.path("/service-ticket/**").uri("lb://service-ticket"))
  .build();}
}
