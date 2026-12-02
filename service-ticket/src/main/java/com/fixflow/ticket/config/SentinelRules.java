package com.fixflow.ticket.config;
import com.alibaba.csp.sentinel.slots.block.RuleConstant; import com.alibaba.csp.sentinel.slots.block.flow.FlowRule; import com.alibaba.csp.sentinel.slots.block.flow.FlowRuleManager; import org.springframework.context.annotation.Configuration; import jakarta.annotation.PostConstruct; import java.util.List;
@Configuration public class SentinelRules {
 @PostConstruct public void load(){FlowRule booking=new FlowRule("ticket-booking");booking.setGrade(RuleConstant.FLOW_GRADE_QPS);booking.setCount(10);FlowRule probe=new FlowRule("ticket-degrade");probe.setGrade(RuleConstant.FLOW_GRADE_QPS);probe.setCount(30);FlowRuleManager.loadRules(List.of(booking,probe));}
}
