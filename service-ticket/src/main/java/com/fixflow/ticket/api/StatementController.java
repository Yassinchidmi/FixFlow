package com.fixflow.ticket.api;
import com.fixflow.common.api.*;
import com.fixflow.ticket.mapper.*;
import com.fixflow.ticket.model.*;
import com.fixflow.ticket.client.CustomerClient;
import com.baomidou.mybatisplus.core.conditions.query.QueryWrapper;
import org.springframework.web.bind.annotation.*;
import org.springframework.jdbc.core.JdbcTemplate;
import java.time.*;import java.math.BigDecimal;import java.util.*;
@RestController @RequestMapping("/service-ticket/reports")
public class StatementController {
 private final RepairTicketMapper tickets;private final TicketInvoiceMapper invoices;private final CustomerClient customers;private final JdbcTemplate db;
 public StatementController(RepairTicketMapper t,TicketInvoiceMapper i,CustomerClient c,JdbcTemplate d){tickets=t;invoices=i;customers=c;db=d;}
 @GetMapping("/monthly") public ApiResponse<Map<String,Object>> monthly(@RequestParam String month,@RequestHeader("X-Account-Id") long account,@RequestHeader("X-Role") String role){
  YearMonth period;try{period=YearMonth.parse(month);}catch(Exception ex){throw new BusinessException(40001,"Choose a month in YYYY-MM format.");}
  var q=new QueryWrapper<RepairTicket>().ge("completed_at",period.atDay(1).atStartOfDay()).lt("completed_at",period.plusMonths(1).atDay(1).atStartOfDay()).orderByAsc("completed_at");
  if(Set.of("CUSTOMER","PROPERTY_MANAGER").contains(role))q.eq("customer_id",account);
  else if("TECHNICIAN".equals(role)){var p=customers.profile(account);if(p.code()!=0||p.data()==null||p.data().technicianId()==null)throw new BusinessException(40301,"Technician account required.");q.eq("technician_id",p.data().technicianId());}
  else if(!Set.of("ADMIN","DISPATCHER").contains(role))throw new BusinessException(40301,"Access denied.");
  var lines=new ArrayList<Map<String,Object>>();BigDecimal total=BigDecimal.ZERO,labour=BigDecimal.ZERO;
  for(var t:tickets.selectList(q)){var i=invoices.forTicket(t.getId());if(i==null)continue;var l=new LinkedHashMap<String,Object>();l.put("ticketId",t.getId());l.put("ticketNumber",t.getTicketNumber());l.put("customer",t.getCustomerName());l.put("addressId",t.getAddressId());l.put("technician",t.getTechnicianName());l.put("completedAt",t.getCompletedAt());l.put("labour",i.getLabour());l.put("parts",i.getParts());l.put("total",i.getTotal());l.put("settled",db.queryForObject("SELECT COUNT(*) FROM technician_settlement WHERE ticket_id=?",Integer.class,t.getId())>0);lines.add(l);total=total.add(i.getTotal());labour=labour.add(i.getLabour());}
  return ApiResponse.ok(Map.of("month",month,"lines",lines,"invoiceTotal",total,"labourTotal",labour,"settlementBasis","Gross labour per completed job; simulated acknowledgement only, no bank transfer."));
 }
 @PostMapping("/settle/{ticketId}") public ApiResponse<Map<String,Object>> settle(@PathVariable long ticketId,@RequestHeader("X-Account-Id") long account,@RequestHeader("X-Role") String role){
  if(!"ADMIN".equals(role))throw new BusinessException(40301,"Only administrators can acknowledge settlement.");var t=tickets.selectById(ticketId);var i=invoices.forTicket(ticketId);if(t==null||i==null)throw new BusinessException(40404,"An invoiced repair is required.");
  db.update("INSERT INTO technician_settlement(ticket_id,technician_id,amount,acknowledged_by,acknowledged_at) SELECT ?,?,?,?,CURRENT_TIMESTAMP WHERE NOT EXISTS (SELECT 1 FROM technician_settlement WHERE ticket_id=?)",ticketId,t.getTechnicianId(),i.getLabour(),account,ticketId);
  return ApiResponse.ok(Map.of("ticketId",ticketId,"amount",i.getLabour(),"state","ACKNOWLEDGED","simulated",true));
 }
}
