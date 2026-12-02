package com.fixflow.ticket.service;

import com.baomidou.mybatisplus.core.conditions.query.QueryWrapper;
import com.fixflow.common.api.ApiResponse;
import com.fixflow.common.api.BusinessException;
import com.fixflow.common.dto.Contracts.*;
import com.fixflow.ticket.client.*;
import com.fixflow.ticket.mapper.*;
import com.fixflow.ticket.model.*;
import com.alibaba.csp.sentinel.annotation.SentinelResource;
import com.alibaba.csp.sentinel.slots.block.BlockException;
import org.slf4j.Logger; import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import java.math.BigDecimal; import java.time.*; import java.time.format.DateTimeFormatter; import java.util.*; import java.util.function.Supplier;

@Service
public class TicketService {
 private static final Logger log=LoggerFactory.getLogger(TicketService.class);
 private static final BigDecimal ZERO=new BigDecimal("0.00");
 private final RepairTicketMapper tickets; private final TicketEventMapper events; private final TicketInvoiceMapper invoices;
 private final CustomerClient customers; private final TechnicianClient technicians; private final PartsClient parts;
 @Value("${fixflow.ticket.diagnostic-fee:60.00}") private BigDecimal diagnosticFee;
 @Value("${fixflow.ticket.default-labour:180.00}") private BigDecimal defaultLabour;
 public TicketService(RepairTicketMapper tickets,TicketEventMapper events,TicketInvoiceMapper invoices,CustomerClient customers,TechnicianClient technicians,PartsClient parts){this.tickets=tickets;this.events=events;this.invoices=invoices;this.customers=customers;this.technicians=technicians;this.parts=parts;}

 public Map<String,Object> preview(long accountId,long applianceId,LocalDate date,String priority,String requestedPart){
  ApplianceView appliance=appliance(accountId,applianceId,0);LocalDate serviceDate=date==null?LocalDate.now().plusDays(1):date;String code=requestedPart==null||requestedPart.isBlank()?defaultPart(appliance.category()):requestedPart;
  PartQuote quote=remote(0,"service-parts",()->parts.quote(code));List<CandidateView> candidates=remote(0,"service-technician",()->technicians.candidates(appliance.address().zoneCode(),appliance.category(),serviceDate));
  BigDecimal estimate=diagnosticFee.add(defaultLabour).add(quote.unitPrice());Map<String,Object> out=new LinkedHashMap<>();out.put("appliance",appliance);out.put("date",serviceDate);out.put("priority",normalizePriority(priority));out.put("diagnosticFee",diagnosticFee);out.put("estimatedLabour",defaultLabour);out.put("part",quote);out.put("candidates",candidates);out.put("estimatedTotal",estimate);out.put("quoteApprovalLimit",new BigDecimal("3000.00"));return out;
 }

 @Transactional(noRollbackFor=BusinessException.class)
 @SentinelResource(value="ticket-booking",blockHandler="bookingBlocked",fallback="bookingFallback",exceptionsToIgnore={BusinessException.class})
 public synchronized TicketCreated createBooking(BookingRequest request,long accountId,String role){
  requireBookingRole(role);if(request==null||request.applianceId()<=0)throw new BusinessException(40001,"Choose an appliance before booking.");
  String idem=request.idempotencyKey()==null||request.idempotencyKey().isBlank()?accountId+":"+request.applianceId()+":"+request.serviceDate()+":"+request.faultCode():request.idempotencyKey();
  RepairTicket same=tickets.byIdempotencyKey(idem);if(same!=null)return created(same,"This request was already received.");RepairTicket open=tickets.openForAppliance(request.applianceId());if(open!=null)return created(open,"This appliance already has an open repair ticket.");
  ApplianceView appliance=appliance(accountId,request.applianceId(),0);LocalDate date=request.serviceDate()==null?LocalDate.now().plusDays(1):request.serviceDate();if(date.isBefore(LocalDate.now()))throw new BusinessException(40001,"Choose today or a future visit date.");
  String priority=normalizePriority(request.priority());String partCode=request.partCode()==null||request.partCode().isBlank()?defaultPart(appliance.category()):request.partCode();PartQuote quote=remote(0,"service-parts",()->parts.quote(partCode));if(!quote.category().equalsIgnoreCase(appliance.category()))throw new BusinessException(40001,"The selected spare part does not match this appliance.");
  boolean rework=request.reworkParentId()!=null;BigDecimal fee=rework?ZERO:diagnosticFee;BigDecimal labour=rework?ZERO:defaultLabour;BigDecimal estimate=fee.add(labour).add(rework?ZERO:quote.unitPrice());
  AccountView customer=remote(0,"service-customer",()->customers.profile(accountId));RepairTicket ticket=new RepairTicket();ticket.setTicketNumber("FF-"+LocalDate.now().format(DateTimeFormatter.BASIC_ISO_DATE)+"-"+UUID.randomUUID().toString().substring(0,8).toUpperCase(Locale.ROOT));ticket.setCustomerId(accountId);ticket.setApplianceId(appliance.id());ticket.setAddressId(appliance.addressId());ticket.setZoneCode(appliance.address().zoneCode());ticket.setCustomerName(customer.fullName());ticket.setApplianceSummary(appliance.brand()+" "+appliance.model());ticket.setTechnicianId(request.technicianId()>0?request.technicianId():null);ticket.setTechnicianName("Pending assignment");ticket.setServiceDate(date);ticket.setTimeWindow(request.timeWindow());ticket.setPartCode(partCode);ticket.setState("DRAFT");ticket.setPriority(priority);ticket.setFaultCode(request.faultCode()==null?"GENERAL":request.faultCode());ticket.setDescription(request.description()==null?"":request.description());ticket.setDiagnosticFee(fee);ticket.setEstimate(estimate);ticket.setPriceCap(request.priceCap()==null?new BigDecimal("3000.00"):request.priceCap());ticket.setLabourAmount(labour);ticket.setPartUnitPrice(quote.unitPrice());ticket.setSlaDeadline(LocalDateTime.now().plusHours(slaHours(priority)));ticket.setCreatedAt(LocalDateTime.now());ticket.setUpdatedAt(LocalDateTime.now());ticket.setReworkParentId(request.reworkParentId());ticket.setActiveApplianceId(appliance.id());ticket.setIdempotencyKey(idem);ticket.setSlaBreached(false);ticket.setCreditIssued(false);ticket.setVersion(0);tickets.insert(ticket);event(ticket,null,"DRAFT","Fault report captured. Booking resources are being secured.",actor(accountId,role));
  if(quote.availableStock()==0){ticket.setFailureMessage("Part unavailable. Expected arrival "+quote.expectedArrivalDate()+".");transition(ticket,"AWAITING_PARTS",ticket.getFailureMessage(),actor(accountId,role));return created(ticket,ticket.getFailureMessage());}
  CandidateView candidate=findCandidate(appliance,date,request.technicianId());if(candidate==null){ticket.setFailureMessage("No certified technician has an open window for this date.");save(ticket);return created(ticket,ticket.getFailureMessage());}
  SlotView free=candidate.openSlots().stream().filter(s->request.timeWindow()==null||request.timeWindow().isBlank()||request.timeWindow().equals(s.window())).findFirst().orElse(null);if(free==null){ticket.setFailureMessage("That technician has no open window at the selected time.");save(ticket);return created(ticket,ticket.getFailureMessage());}
  ticket.setTechnicianId(candidate.technician().id());ticket.setTechnicianName(candidate.technician().name());ticket.setSlotId(free.id());ticket.setTimeWindow(free.window());save(ticket);
  SlotLockResult acquiredLock=null;ReservationView acquiredReservation=null;boolean holdAcquired=false;
  try{
   acquiredLock=remote(ticket.getId(),"service-technician",()->technicians.lock(new SlotLockCommand(ticket.getTechnicianId(),ticket.getSlotId(),ticket.getId())));ticket.setSlotLockId(acquiredLock.lockId());save(ticket);
   acquiredReservation=remote(ticket.getId(),"service-parts",()->parts.reserve(new ReservationCommand(partCode,ticket.getId(),1,"Central Warehouse")));ticket.setReservationId(acquiredReservation.id());ticket.setPartUnitPrice(acquiredReservation.unitPrice());save(ticket);
   BigDecimal holdAmount=fee.add(rework?ZERO:quote.unitPrice().add(labour));ticket.setAuthorizationAmount(holdAmount);save(ticket);
   remote(ticket.getId(),"service-customer",()->customers.hold(new HoldCommand(accountId,ticket.getId(),holdAmount,"BOOKING")));holdAcquired=true;
   SlotLockResult locked=acquiredLock;ReservationView reserved=acquiredReservation;
   remote(ticket.getId(),"service-technician",()->technicians.confirm(new SlotConfirmCommand(ticket.getSlotId(),locked.lockId(),ticket.getId())));
   remote(ticket.getId(),"service-parts",()->parts.confirm(new ReservationAction(reserved.id(),ticket.getId(),"CONFIRM")));
   remote(ticket.getId(),"service-customer",()->customers.confirm(new HoldCommand(accountId,ticket.getId(),holdAmount,"BOOKING")));
   ticket.setFailureMessage(null);transition(ticket,"SCHEDULED","Technician slot, part and payment authorization secured.",actor(accountId,role));return created(ticket,"Booking confirmed. Your visit is scheduled.");
  }catch(BusinessException ex){compensate(ticket,acquiredLock,acquiredReservation,holdAcquired,ex.getMessage());if(ex.getCode()==40902){ticket.setFailureMessage("Part unavailable. The visit is parked until stock is replenished.");transition(ticket,"AWAITING_PARTS",ticket.getFailureMessage(),actor(accountId,role));return created(ticket,ticket.getFailureMessage());}ticket.setFailureMessage(ex.getMessage());ticket.setState("CANCELLED");ticket.setActiveApplianceId(null);ticket.setUpdatedAt(LocalDateTime.now());tickets.updateById(ticket);event(ticket,"DRAFT","CANCELLED","Booking failed; reserved resources were released. "+ex.getMessage(),actor(accountId,role));throw ex;
  }catch(RuntimeException ex){compensate(ticket,acquiredLock,acquiredReservation,holdAcquired,ex.getMessage());ticket.setFailureMessage("A booking service is unavailable; acquired resources were released.");ticket.setState("CANCELLED");ticket.setActiveApplianceId(null);ticket.setUpdatedAt(LocalDateTime.now());tickets.updateById(ticket);event(ticket,"DRAFT","CANCELLED",ticket.getFailureMessage(),actor(accountId,role));throw new BusinessException(50301,ticket.getFailureMessage());}
 }
 public TicketCreated bookingBlocked(BookingRequest r,long id,String role,BlockException ex){throw new BusinessException(42901,"Booking is busy right now. Wait a moment and try again.");}
 public TicketCreated bookingFallback(BookingRequest r,long id,String role,Throwable ex){throw new BusinessException(50301,"A booking service is unavailable. No ticket was scheduled; please retry.");}

 public List<TicketRow> list(String state,String search,long accountId,String role){
  var q=new QueryWrapper<RepairTicket>().orderByDesc("created_at");if(state!=null&&!state.isBlank())q.eq("state",state.toUpperCase(Locale.ROOT));
  if("CUSTOMER".equals(role)||"PROPERTY_MANAGER".equals(role))q.eq("customer_id",accountId);else if("TECHNICIAN".equals(role))q.eq("technician_id",technicianId(accountId));else requireOps(role);
  if(search!=null&&!search.isBlank())q.and(w->w.like("ticket_number",search).or().like("customer_name",search).or().like("fault_code",search));return tickets.selectList(q).stream().map(this::row).toList();
 }
 public List<TicketRow> exceptions(long accountId,String role){requireOps(role);return tickets.selectList(new QueryWrapper<RepairTicket>().orderByDesc("updated_at")).stream().filter(t->Set.of("AWAITING_PARTS","APPROVAL_PENDING","DRAFT").contains(t.getState())||Boolean.TRUE.equals(t.getSlaBreached())).map(this::row).toList();}

 public TicketDetail detail(long id,long accountId,String role){
  RepairTicket t=requireTicket(id);authorize(t,accountId,role);AccountView account=remote(id,"service-customer",()->customers.profile(t.getCustomerId()));ApplianceView appliance=appliance(t.getCustomerId(),t.getApplianceId(),id);
  TechnicianView tech=t.getTechnicianId()==null?null:remote(id,"service-technician",()->technicians.technician(t.getTechnicianId()));
  SlotView slot=t.getServiceDate()==null||t.getSlotId()==null?null:remote(id,"service-technician",()->technicians.slots(t.getServiceDate())).stream().filter(s->s.id()==t.getSlotId()).findFirst().orElse(null);
  PartQuote part=t.getPartCode()==null?null:remote(id,"service-parts",()->parts.quote(t.getPartCode()));String rState=Set.of("CANCELLED","REJECTED").contains(t.getState())?"RELEASED":Set.of("INVOICED","CLOSED").contains(t.getState())?"CONSUMED":"RESERVED";
  ReservationView reservation=t.getReservationId()==null?null:new ReservationView(t.getReservationId(),t.getPartCode(),t.getId(),1,rState,"Central Warehouse",t.getPartUnitPrice());HoldView hold=remote(id,"service-customer",()->customers.holdStatus(t.getCustomerId(),t.getId()));TicketInvoice invoice=invoices.forTicket(id);
  InvoiceView iv=invoice==null?null:new InvoiceView(invoice.getId(),invoice.getTicketId(),invoice.getDiagnosticFee(),invoice.getLabour(),invoice.getParts(),invoice.getCredit(),invoice.getTotal(),invoice.getWarrantyUntil());
  List<TimelineEvent> timeline=events.forTicket(id).stream().map(e->new TimelineEvent(e.getToState(),label(e.getToState()),e.getNote(),e.getCreatedAt(),e.getActor())).toList();
  return new TicketDetail(t.getId(),t.getTicketNumber(),t.getCustomerId(),account.fullName(),account.phoneMasked(),appliance.address(),appliance,tech,slot,part,reservation,t.getState(),t.getPriority(),t.getFaultCode(),t.getDescription(),t.getDiagnosis(),t.getDiagnosticFee(),t.getEstimate(),t.getQuote(),t.getPriceCap(),t.getCancellationFee(),t.getSlaDeadline(),t.getDispatchAt(),t.getCompletedAt(),t.getReworkParentId(),hold,iv,timeline);
 }
 public Map<String,Object> previewAsCustomer(long applianceId,long accountId,LocalDate date,String priority,String partCode){return preview(accountId,applianceId,date,priority,partCode);}

 @Transactional public TicketRow dispatch(long id,long accountId,String role){requireOps(role);RepairTicket t=requireTicket(id);expect(t,"SCHEDULED");t.setDispatchAt(LocalDateTime.now());transition(t,"DISPATCHED","Dispatcher confirmed the technician assignment.",actor(accountId,role));return row(t);}
 @Transactional public TicketRow checkIn(long id,long accountId,String role){RepairTicket t=requireTicket(id);authorizeTechnicianOrOps(t,accountId,role);expect(t,"DISPATCHED");transition(t,"ON_SITE","Technician checked in at the service address.",actor(accountId,role));return row(t);}
 @Transactional public TicketDetail diagnose(long id,DiagnosisRequest request,long accountId,String role){
  RepairTicket t=requireTicket(id);authorizeTechnicianOrOps(t,accountId,role);if(!Set.of("DISPATCHED","ON_SITE").contains(t.getState()))throw new BusinessException(40910,"Diagnosis can be recorded after dispatch or check-in.");
  String code=request.partCode()==null||request.partCode().isBlank()?t.getPartCode():request.partCode();PartQuote quote=remote(id,"service-parts",()->parts.quote(code));
  if(!Objects.equals(code,t.getPartCode())){ReservationView replacement=remote(id,"service-parts",()->parts.reserve(new ReservationCommand(code,id,1,"Central Warehouse")));remote(id,"service-parts",()->parts.confirm(new ReservationAction(replacement.id(),id,"CONFIRM")));if(t.getReservationId()!=null)remote(id,"service-parts",()->parts.release(new ReservationAction(t.getReservationId(),id,"RELEASE")));t.setReservationId(replacement.id());t.setPartCode(code);}
  BigDecimal labour=t.getReworkParentId()==null?(request.labour()==null?defaultLabour:request.labour()):ZERO;BigDecimal partAmount=t.getReworkParentId()==null?quote.unitPrice():ZERO;BigDecimal total=labour.add(partAmount);t.setDiagnosis(request.diagnosis());t.setLabourAmount(labour);t.setPartUnitPrice(quote.unitPrice());t.setQuote(total);t.setFailureMessage(null);
  transition(t,"DIAGNOSED","Technician recorded the diagnosis and repair estimate.",actor(accountId,role));
  try{BigDecimal hold=t.getDiagnosticFee().add(total);remote(id,"service-customer",()->customers.hold(new HoldCommand(t.getCustomerId(),id,hold,"QUOTE")));t.setAuthorizationAmount(hold);if(total.compareTo(new BigDecimal("3000.00"))<=0)transition(t,"APPROVED","Quote is within the automatic approval limit.",actor(accountId,role));else transition(t,"APPROVAL_PENDING","Quote exceeds 3,000 and needs customer approval.",actor(accountId,role));}
  catch(BusinessException ex){t.setFailureMessage("Available balance needs to cover the updated quote. "+ex.getMessage());transition(t,"APPROVAL_PENDING",t.getFailureMessage(),actor(accountId,role));}
  return detail(id,accountId,role);
 }
 @Transactional public TicketDetail approve(long id,ApprovalRequest request,long accountId,String role){
  RepairTicket t=requireTicket(id);authorizeCustomerOrOps(t,accountId,role);expect(t,"APPROVAL_PENDING");if(!request.approved()){releaseResources(t,"Quote rejected");transition(t,"REJECTED",request.reason()==null?"Customer declined the quote.":request.reason(),actor(accountId,role));return detail(id,accountId,role);}
  BigDecimal hold=t.getDiagnosticFee().add(t.getQuote()==null?ZERO:t.getQuote());remote(id,"service-customer",()->customers.hold(new HoldCommand(t.getCustomerId(),id,hold,"QUOTE")));remote(id,"service-customer",()->customers.confirm(new HoldCommand(t.getCustomerId(),id,hold,"QUOTE")));t.setAuthorizationAmount(hold);transition(t,"APPROVED","Customer approved the repair quote.",actor(accountId,role));return detail(id,accountId,role);
 }
 @Transactional public TicketRow startRepair(long id,long accountId,String role){RepairTicket t=requireTicket(id);authorizeTechnicianOrOps(t,accountId,role);expect(t,"APPROVED");transition(t,"REPAIRING","Technician started the repair.",actor(accountId,role));return row(t);}
 @Transactional public TicketDetail complete(long id,CompletionRequest request,long accountId,String role){
  RepairTicket t=requireTicket(id);authorizeTechnicianOrOps(t,accountId,role);if("INVOICED".equals(t.getState())||"CLOSED".equals(t.getState()))return detail(id,accountId,role);expect(t,"REPAIRING");
  BigDecimal labour=t.getReworkParentId()==null?(request.labour()==null?t.getLabourAmount():request.labour()):ZERO;BigDecimal partAmount=t.getReworkParentId()==null?t.getPartUnitPrice():ZERO;BigDecimal total=labour.add(partAmount);
  if(t.getReservationId()!=null)remote(id,"service-parts",()->parts.consume(new ReservationAction(t.getReservationId(),id,"CONSUME")));
  remote(id,"service-customer",()->customers.capture(new CaptureCommand(t.getCustomerId(),id,total)));
  TicketInvoice invoice=new TicketInvoice();invoice.setTicketId(id);invoice.setDiagnosticFee(t.getDiagnosticFee());invoice.setLabour(labour);invoice.setParts(partAmount);invoice.setCredit(t.getDiagnosticFee());invoice.setTotal(total);invoice.setWarrantyUntil(LocalDate.now().plusDays(90));invoices.insert(invoice);
  t.setLabourAmount(labour);t.setQuote(total);t.setCompletedAt(LocalDateTime.now());transition(t,"COMPLETED",request.workSummary()==null?"Repair completed; reserved part consumed.":request.workSummary(),actor(accountId,role));transition(t,"INVOICED","Invoice issued; payment captured and 90-day warranty started.",actor(accountId,role));return detail(id,accountId,role);
 }
 @Transactional public TicketRow close(long id,long accountId,String role){RepairTicket t=requireTicket(id);authorizeCustomerOrOps(t,accountId,role);expect(t,"INVOICED");transition(t,"CLOSED","Ticket paid and archived.",actor(accountId,role));return row(t);}
 @Transactional public CancellationResult cancel(long id,String reason,long accountId,String role){
  RepairTicket t=requireTicket(id);authorizeCustomerOrOps(t,accountId,role);if(Set.of("CANCELLED","CLOSED","REJECTED").contains(t.getState()))return new CancellationResult(id,t.getState(),t.getCancellationFee()==null?ZERO:t.getCancellationFee(),"Ticket is already closed.");
  if(Set.of("COMPLETED","INVOICED").contains(t.getState()))throw new BusinessException(40910,"A completed repair cannot be cancelled.");boolean dispatched=t.getDispatchAt()!=null;BigDecimal fee=dispatched?t.getDiagnosticFee().multiply(new BigDecimal("0.50")).setScale(2):ZERO;
  releaseSlot(t);releasePart(t);if(dispatched)remote(id,"service-customer",()->customers.capture(new CaptureCommand(t.getCustomerId(),id,fee)));else remote(id,"service-customer",()->customers.release(new ReleaseCommand(t.getCustomerId(),id,reason==null?"Customer cancellation":reason)));
  t.setCancellationFee(fee);transition(t,"CANCELLED",dispatched?"Cancelled after dispatch; 50% callout fee captured.":"Cancelled before dispatch; no fee applied.",actor(accountId,role));return new CancellationResult(id,"CANCELLED",fee,dispatched?"Cancellation fee applied.":"Booking cancelled with no fee.");
 }
 @Transactional public TicketCreated retry(long id,long accountId,String role){
  requireOps(role);RepairTicket t=requireTicket(id);if(!Set.of("AWAITING_PARTS","DRAFT").contains(t.getState()))throw new BusinessException(40910,"Only parked bookings can be retried.");ApplianceView appliance=appliance(t.getCustomerId(),t.getApplianceId(),id);PartQuote q=remote(id,"service-parts",()->parts.quote(t.getPartCode()));if(q.availableStock()<1)throw new BusinessException(40902,"The part is still out of stock; expected arrival "+q.expectedArrivalDate()+".");
  LocalDate date=t.getServiceDate().isBefore(LocalDate.now())?LocalDate.now().plusDays(1):t.getServiceDate();List<CandidateView> options=remote(id,"service-technician",()->technicians.candidates(appliance.address().zoneCode(),appliance.category(),date));CandidateView candidate=options.stream().filter(c->t.getTechnicianId()==null||c.technician().id()==t.getTechnicianId()).findFirst().orElseGet(()->options.stream().findFirst().orElse(null));if(candidate==null)throw new BusinessException(40901,"No certified technician has an open window yet.");SlotView free=candidate.openSlots().getFirst();
  SlotLockResult lock=null;ReservationView reservation=null;boolean held=false;try{
   lock=remote(id,"service-technician",()->technicians.lock(new SlotLockCommand(candidate.technician().id(),free.id(),id)));SlotLockResult locked=lock;
   reservation=remote(id,"service-parts",()->parts.reserve(new ReservationCommand(t.getPartCode(),id,1,"Central Warehouse")));ReservationView reserved=reservation;
   BigDecimal hold=t.getDiagnosticFee().add(t.getReworkParentId()==null?q.unitPrice().add(defaultLabour):ZERO);remote(id,"service-customer",()->customers.hold(new HoldCommand(t.getCustomerId(),id,hold,"BOOKING")));held=true;
   remote(id,"service-technician",()->technicians.confirm(new SlotConfirmCommand(free.id(),locked.lockId(),id)));remote(id,"service-parts",()->parts.confirm(new ReservationAction(reserved.id(),id,"CONFIRM")));remote(id,"service-customer",()->customers.confirm(new HoldCommand(t.getCustomerId(),id,hold,"BOOKING")));
   t.setSlotId(free.id());t.setSlotLockId(locked.lockId());t.setTechnicianId(candidate.technician().id());t.setTechnicianName(candidate.technician().name());t.setServiceDate(date);t.setTimeWindow(free.window());t.setReservationId(reserved.id());t.setAuthorizationAmount(hold);t.setPartUnitPrice(q.unitPrice());t.setEstimate(hold);t.setFailureMessage(null);transition(t,"SCHEDULED","Resources secured after exception retry.",actor(accountId,role));return created(t,"The parked visit is now scheduled.");
  }catch(RuntimeException ex){compensate(t,lock,reservation,held,ex.getMessage());if(ex instanceof BusinessException b)throw b;throw new BusinessException(50301,"Could not retry the booking. Acquired resources were released.");}
 }
 @Transactional public TicketCreated requestRework(long id,long accountId,String role){
  RepairTicket parent=requireTicket(id);authorizeCustomerOrOps(parent,accountId,role);TicketInvoice invoice=invoices.forTicket(id);if(invoice==null||invoice.getWarrantyUntil().isBefore(LocalDate.now()))throw new BusinessException(40911,"The warranty has expired or no invoice exists.");
  BookingRequest req=new BookingRequest(parent.getApplianceId(),"WARRANTY_REWORK","Warranty rework for "+parent.getTicketNumber(),"STANDARD",LocalDate.now().plusDays(1),null,parent.getTechnicianId(),parent.getPartCode(),UUID.randomUUID().toString(),ZERO,id);return createBooking(req,parent.getCustomerId(),"CUSTOMER");
 }

 public GovernanceProbe lbProbe(int count){int n=Math.max(1,Math.min(count,12));List<String> ports=new ArrayList<>();for(int i=0;i<n;i++){Map<String,String> m=remote(0,"service-technician",technicians::port);ports.add(m.get("port"));}return new GovernanceProbe("Spring Cloud LoadBalancer",ports,"Each response resolves service-technician through Nacos discovery.");}
 @SentinelResource(value="ticket-degrade",fallback="degradeFallback") public GovernanceProbe degrade(boolean fail){if(fail)throw new IllegalStateException("Deliberate governance probe failure");return new GovernanceProbe("Sentinel",List.of("normal"),"Ticket service responded normally.");}
 public GovernanceProbe degradeFallback(boolean fail,Throwable ex){return new GovernanceProbe("Sentinel fallback",List.of("fallback"),"The probe degraded safely. Retry after the dependency recovers.");}

 @Scheduled(fixedDelay=60000) public void scanSlaBreaches(){
  LocalDateTime threshold=LocalDateTime.now().minusHours(2);List<RepairTicket> active=tickets.selectList(new QueryWrapper<RepairTicket>().isNotNull("sla_deadline").lt("sla_deadline",threshold).in("state","SCHEDULED","DISPATCHED","ON_SITE","DIAGNOSED","APPROVAL_PENDING","APPROVED","REPAIRING"));
  for(RepairTicket t:active){if(Boolean.TRUE.equals(t.getCreditIssued()))continue;try{remote(t.getId(),"service-customer",()->customers.credit(new CreditCommand(t.getCustomerId(),t.getId(),t.getDiagnosticFee(),"SLA missed by more than two hours")));t.setSlaBreached(true);t.setCreditIssued(true);save(t);event(t,t.getState(),t.getState(),"SLA breach credit of "+t.getDiagnosticFee()+" was added to the customer balance.","SYSTEM");}catch(RuntimeException ex){log.warn("SLA credit retry ticket={} reason={}",t.getId(),ex.getMessage());}}
 }
 @Scheduled(fixedDelay=60000) public void cleanStaleDrafts(){for(RepairTicket t:tickets.staleDrafts(LocalDateTime.now().minusMinutes(15))){try{releaseResources(t,"Incomplete booking expired");t.setFailureMessage("Booking timed out; any reserved resources were released.");transition(t,"CANCELLED",t.getFailureMessage(),"SYSTEM");}catch(RuntimeException ex){log.error("BOOKING_COMPENSATION_RETRY ticket={} reason={}",t.getId(),ex.getMessage());}}}
 private CandidateView findCandidate(ApplianceView appliance,LocalDate date,long technicianId){List<CandidateView> list=remote(0,"service-technician",()->technicians.candidates(appliance.address().zoneCode(),appliance.category(),date));return list.stream().filter(c->technicianId<=0||c.technician().id()==technicianId).findFirst().orElse(null);}
 private ApplianceView appliance(long accountId,long applianceId,long ticketId){List<ApplianceView> list=remote(ticketId,"service-customer",()->customers.appliances(accountId));return list.stream().filter(a->a.id()==applianceId).findFirst().orElseThrow(()->new BusinessException(40404,"The selected appliance was not found on your account."));}
 private void compensate(RepairTicket t,SlotLockResult lock,ReservationView reservation,boolean hold,String reason){
  if(hold)try{remote(t.getId(),"service-customer",()->customers.release(new ReleaseCommand(t.getCustomerId(),t.getId(),"Booking compensation: "+reason)));}catch(RuntimeException e){log.error("COMPENSATION_FAILED ticket={} resource=authorization",t.getId(),e);}
  if(reservation!=null)try{remote(t.getId(),"service-parts",()->parts.release(new ReservationAction(reservation.id(),t.getId(),"RELEASE")));}catch(RuntimeException e){log.error("COMPENSATION_FAILED ticket={} resource=part",t.getId(),e);}
  if(lock!=null)try{remote(t.getId(),"service-technician",()->technicians.release(new SlotReleaseCommand(t.getSlotId(),lock.lockId(),t.getId())));}catch(RuntimeException e){log.error("COMPENSATION_FAILED ticket={} resource=slot",t.getId(),e);}
 }
 private void releaseResources(RepairTicket t,String reason){releaseSlot(t);releasePart(t);remote(t.getId(),"service-customer",()->customers.release(new ReleaseCommand(t.getCustomerId(),t.getId(),reason)));}
 private void releaseSlot(RepairTicket t){if(t.getSlotId()!=null&&t.getSlotLockId()!=null)remote(t.getId(),"service-technician",()->technicians.release(new SlotReleaseCommand(t.getSlotId(),t.getSlotLockId(),t.getId())));}
 private void releasePart(RepairTicket t){if(t.getReservationId()!=null)remote(t.getId(),"service-parts",()->parts.release(new ReservationAction(t.getReservationId(),t.getId(),"RELEASE")));}
 private RepairTicket requireTicket(long id){RepairTicket t=tickets.selectById(id);if(t==null)throw new BusinessException(40404,"Repair ticket was not found.");return t;}
 private void authorize(RepairTicket t,long accountId,String role){if("DISPATCHER".equals(role)||"ADMIN".equals(role))return;if(("CUSTOMER".equals(role)||"PROPERTY_MANAGER".equals(role))&&t.getCustomerId()==accountId)return;if("TECHNICIAN".equals(role)&&t.getTechnicianId()!=null&&t.getTechnicianId()==technicianId(accountId))return;throw new BusinessException(40301,"You cannot access this ticket.");}
 private void authorizeCustomerOrOps(RepairTicket t,long id,String role){if(("CUSTOMER".equals(role)||"PROPERTY_MANAGER".equals(role))&&t.getCustomerId()==id)return;if("DISPATCHER".equals(role)||"ADMIN".equals(role))return;throw new BusinessException(40301,"This action is not available to your role.");}
 private void authorizeTechnicianOrOps(RepairTicket t,long id,String role){if("DISPATCHER".equals(role)||"ADMIN".equals(role))return;if("TECHNICIAN".equals(role)&&t.getTechnicianId()!=null&&t.getTechnicianId()==technicianId(id))return;throw new BusinessException(40301,"Only the assigned technician or dispatch desk can do this.");}
 private long technicianId(long accountId){AccountView p=remote(0,"service-customer",()->customers.profile(accountId));if(p.technicianId()==null)throw new BusinessException(40301,"This account is not linked to a technician.");return p.technicianId();}
 private void requireOps(String role){if(!"DISPATCHER".equals(role)&&!"ADMIN".equals(role))throw new BusinessException(40301,"This operation is for the dispatch desk.");}
 private void requireBookingRole(String role){if(!Set.of("CUSTOMER","PROPERTY_MANAGER","DISPATCHER").contains(role))throw new BusinessException(40301,"Your role cannot create a repair booking.");}
 private void expect(RepairTicket t,String state){if(!state.equals(t.getState()))throw new BusinessException(40910,"Ticket is "+t.getState()+"; this action requires "+state+".");}
 private void transition(RepairTicket t,String state,String note,String actor){String old=t.getState();t.setState(state);t.setUpdatedAt(LocalDateTime.now());if(Set.of("CANCELLED","REJECTED","CLOSED").contains(state))t.setActiveApplianceId(null);tickets.updateById(t);event(t,old,state,note,actor);}
 private void save(RepairTicket t){t.setUpdatedAt(LocalDateTime.now());tickets.updateById(t);}
 private void event(RepairTicket t,String from,String to,String note,String actor){TicketEvent e=new TicketEvent();e.setTicketId(t.getId());e.setFromState(from);e.setToState(to);e.setNote(note);e.setActor(actor);e.setCreatedAt(LocalDateTime.now());events.insert(e);}
 private TicketCreated created(RepairTicket t,String message){return new TicketCreated(t.getId(),t.getState(),message,t.getEstimate(),t.getSlaDeadline());}
 private TicketRow row(RepairTicket t){return new TicketRow(t.getId(),t.getTicketNumber(),t.getCustomerName(),t.getApplianceSummary(),t.getZoneCode(),t.getTechnicianName(),t.getServiceDate(),t.getTimeWindow(),t.getPriority(),t.getState(),t.getQuote()==null?t.getEstimate():t.getQuote(),t.getSlaDeadline(),Boolean.TRUE.equals(t.getSlaBreached()));}
 private String actor(long id,String role){return role+":"+id;}
 private String defaultPart(String category){return switch(category.toUpperCase(Locale.ROOT)){case "REFRIGERATION"->"FRIDGE_COMPRESSOR";case "LAUNDRY"->"WASHER_PUMP";case "KITCHEN"->"DISHWASHER_PUMP";default->throw new BusinessException(40001,"This appliance category is not supported for booking.");};}
 private String normalizePriority(String p){String value=p==null?"STANDARD":p.toUpperCase(Locale.ROOT);if(!Set.of("EMERGENCY","STANDARD","SCHEDULED").contains(value))throw new BusinessException(40001,"Priority must be emergency, standard or scheduled.");return value;}
 private int slaHours(String priority){return switch(priority){case "EMERGENCY"->4;case "SCHEDULED"->48;default->24;};}
 private String label(String state){if(state==null)return "Created";String label=state.toLowerCase(Locale.ROOT).replace('_',' ');return Character.toUpperCase(label.charAt(0))+label.substring(1);}
 private <T>T remote(long ticketId,String callee,Supplier<ApiResponse<T>> action){long start=System.nanoTime();try{ApiResponse<T> response=action.get();if(response==null)throw new BusinessException(50301,"A downstream service returned no response.");if(response.code()!=0)throw new BusinessException(response.code(),response.message());log.info("BOOKING_CHAIN ticket={} callee={} durationMs={} outcome=success",ticketId,callee,(System.nanoTime()-start)/1_000_000);return response.data();}catch(RuntimeException ex){log.info("BOOKING_CHAIN ticket={} callee={} durationMs={} outcome=failed reason={}",ticketId,callee,(System.nanoTime()-start)/1_000_000,ex.getMessage());if(ex instanceof BusinessException)throw ex;throw new BusinessException(50301,"Service "+callee+" is busy. Retry in a moment.");}}
}
