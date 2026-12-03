package com.fixflow.tech.service;

import com.baomidou.mybatisplus.core.conditions.query.QueryWrapper; import com.fixflow.common.api.BusinessException; import com.fixflow.common.dto.Contracts.*; import com.fixflow.tech.mapper.*; import com.fixflow.tech.model.*;
import org.springframework.beans.factory.annotation.Value; import org.springframework.scheduling.annotation.Scheduled; import org.springframework.stereotype.Service; import org.springframework.transaction.annotation.Transactional;
import java.time.*; import java.util.*;

@Service public class TechnicianService {
 private final TechnicianMapper technicians; private final DispatchSlotMapper slots; @Value("${server.port}") private String port;
 public TechnicianService(TechnicianMapper technicians,DispatchSlotMapper slots){this.technicians=technicians;this.slots=slots;}
 public List<CandidateView> candidates(CandidateQuery q){if(q.date()==null||q.zoneCode()==null||q.category()==null)throw new BusinessException(40001,"Zone, appliance category and date are required.");var out=new ArrayList<CandidateView>();for(Technician t:technicians.selectList(new QueryWrapper<Technician>().orderByAsc("id"))){if(!csv(t.getZoneCodes()).contains(q.zoneCode())||!csv(t.getCertifications()).contains(q.category()))continue;var open=slots.openFor(t.getId(),q.date()).stream().filter(this::futureSlot).map(this::slotView).toList();if(!open.isEmpty())out.add(new CandidateView(techView(t),open));}return out;}
 public TechnicianView getTechnician(long id){Technician t=technicians.selectById(id);if(t==null)throw new BusinessException(40404,"Technician was not found.");return techView(t);}
 public List<SlotView> board(LocalDate date){return slots.forDate(date).stream().map(this::slotView).toList();}
 public SlotView slot(long id){DispatchSlot s=slots.selectById(id);if(s==null)throw new BusinessException(40404,"Dispatch slot was not found.");return slotView(s);}
 @Transactional public SlotLockResult lock(SlotLockCommand c){DispatchSlot s=slots.selectById(c.slotId());if(s==null||!s.getTechnicianId().equals(c.technicianId()))throw new BusinessException(40901,"This visit window is no longer available.");if(!futureSlot(s))throw new BusinessException(40001,"Choose a future visit date.");String id=UUID.randomUUID().toString();LocalDateTime expiry=LocalDateTime.now().plusMinutes(15);if(slots.lock(c.slotId(),c.ticketId(),id,expiry)==0)throw new BusinessException(40901,"This visit window has just been taken.");return new SlotLockResult(id,expiry.atZone(ZoneId.systemDefault()).toInstant(),slot(c.slotId()));}
 @Transactional public SlotView confirm(SlotConfirmCommand c){DispatchSlot current=slots.selectById(c.slotId());if(current!=null&&"BOOKED".equals(current.getState())&&java.util.Objects.equals(current.getLockId(),c.lockId())&&java.util.Objects.equals(current.getTicketId(),c.ticketId()))return slotView(current);if(slots.confirm(c.slotId(),c.lockId(),c.ticketId())==0)throw new BusinessException(40901,"The slot lock expired before the booking was confirmed.");return slot(c.slotId());}
 @Transactional public SlotView release(SlotReleaseCommand c){int changed=slots.release(c.slotId(),c.lockId(),c.ticketId());if(changed==0){DispatchSlot current=slots.selectById(c.slotId());if(current!=null&&"OPEN".equals(current.getState()))return slotView(current);throw new BusinessException(40901,"The slot could not be released because its lock no longer matches.");}return slot(c.slotId());}
 @Transactional public int releaseTicket(long ticketId){return slots.releaseTicket(ticketId);}
 @Transactional public TechnicianView updateSkills(long id,List<String> zones,List<String> certifications){
  if(zones==null||zones.isEmpty()||!Set.of("Zone A","Zone B","Zone C").containsAll(zones)||certifications==null||certifications.isEmpty()||!Set.of("REFRIGERATION","LAUNDRY","KITCHEN").containsAll(certifications))throw new BusinessException(40001,"Select supported zones and at least one appliance certification.");
  Technician t=technicians.selectById(id);if(t==null)throw new BusinessException(40404,"Technician was not found.");
  if(!new HashSet<>(zones).containsAll(csv(t.getZoneCodes()))||!new HashSet<>(certifications).containsAll(csv(t.getCertifications()))){long active=slots.selectCount(new QueryWrapper<DispatchSlot>().eq("technician_id",id).in("state","HELD","BOOKED").ge("work_date",LocalDate.now()));if(active>0)throw new BusinessException(40910,"Release future assignments before removing zones or certifications.");}
  t.setZoneCodes(String.join(",",new LinkedHashSet<>(zones)));t.setCertifications(String.join(",",new LinkedHashSet<>(certifications)));technicians.updateById(t);return techView(t);
 }
 public String port(){return port;}
 public List<TechnicianView> allTechnicians(){return technicians.selectList(new QueryWrapper<Technician>().orderByAsc("id")).stream().map(this::techView).toList();}
 @Scheduled(fixedDelay=60000) public void expireLocks(){slots.expire(LocalDateTime.now());}
 private TechnicianView techView(Technician t){return new TechnicianView(t.getId(),t.getDisplayName(),csv(t.getZoneCodes()),csv(t.getCertifications()),t.getRating(),t.getDailyCap());}
 private SlotView slotView(DispatchSlot s){return new SlotView(s.getId(),s.getTechnicianId(),s.getWorkDate(),s.getTimeWindow(),s.getState(),s.getLockId(),s.getLockExpiresAt()==null?null:s.getLockExpiresAt().atZone(ZoneId.systemDefault()).toInstant(),s.getTicketId());}
 private boolean futureSlot(DispatchSlot s){return s.getWorkDate().isAfter(LocalDate.now())||(s.getWorkDate().equals(LocalDate.now())&&java.time.LocalTime.parse(s.getTimeWindow().substring(0,5)).isAfter(java.time.LocalTime.now()));}
 private static List<String> csv(String s){return s==null||s.isBlank()?List.of():Arrays.stream(s.split(",")).map(String::trim).toList();}
}
