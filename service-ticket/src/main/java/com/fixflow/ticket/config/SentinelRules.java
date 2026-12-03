package com.fixflow.ticket.config;
import com.alibaba.csp.sentinel.slots.block.RuleConstant; import com.alibaba.csp.sentinel.slots.block.flow.FlowRule; import com.alibaba.csp.sentinel.slots.block.flow.FlowRuleManager; import org.springframework.context.annotation.Configuration; import jakarta.annotation.PostConstruct; import java.util.List;
@Configuration public class SentinelRules {
 @PostConstruct public void load(){FlowRule booking=new FlowRule("ticket-booking");booking.setGrade(RuleConstant.FLOW_GRADE_QPS);booking.setCount(10);FlowRule probe=new FlowRule("ticket-degrade");probe.setGrade(RuleConstant.FLOW_GRADE_QPS);probe.setCount(30);FlowRuleManager.loadRules(List.of(booking,probe));
  var breaker=new com.alibaba.csp.sentinel.slots.block.degrade.DegradeRule("ticket-degrade");breaker.setGrade(RuleConstant.DEGRADE_GRADE_EXCEPTION_RATIO);breaker.setCount(0.5);breaker.setMinRequestAmount(4);breaker.setStatIntervalMs(10000);breaker.setTimeWindow(5);com.alibaba.csp.sentinel.slots.block.degrade.DegradeRuleManager.loadRules(List.of(breaker));}
}
