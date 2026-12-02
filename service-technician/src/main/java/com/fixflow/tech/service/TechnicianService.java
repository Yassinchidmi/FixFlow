package com.fixflow.tech.service;

import com.baomidou.mybatisplus.core.conditions.query.QueryWrapper; import com.fixflow.common.api.BusinessException; import com.fixflow.common.dto.Contracts.*; import com.fixflow.tech.mapper.*; import com.fixflow.tech.model.*;
import org.springframework.beans.factory.annotation.Value; import org.springframework.scheduling.annotation.Scheduled; import org.springframework.stereotype.Service; import org.springframework.transaction.annotation.Transactional;
import java.time.*; import java.util.*;

@Service public class TechnicianService {
 private final TechnicianMapper technicians; private final DispatchSlotMapper slots; @Value("${server.port}") private String port;
 public TechnicianService(TechnicianMapper technicians,DispatchSlotMapper slots){this.technicians=technicians;this.slots=slots;}
 public List<CandidateView> candidates(CandidateQuery q){if(q.date()==null||q.zoneCode()==null||q.category()==null)throw new BusinessException(40001,"Zone, appliance category and date are required.");var out=new ArrayList<CandidateView>();for(Technician t:technicians.selectList(new QueryWrapper<Technician>().orderByAsc("id"))){if(!csv(t.getZoneCodes()).contains(q.zoneCode())||!csv(t.getCertifications()).contains(q.category()))continue;var open=slots.openFor(t.getId(),q.date()).stream().map(this::slotView).toList();if(!open.isEmpty())out.add(new CandidateView(techView(t),open));}return out;}
 public TechnicianView getTechnician(long id){Technician t=technicians.selectById(id);if(t==null)throw new BusinessException(40404,"Technician was not found.");return techView(t);}
 public List<SlotView> board(LocalDate date){return slots.forDate(date).stream().map(this::slotView).toList();}
 public SlotView slot(long id){DispatchSlot s=slots.selectById(id);if(s==null)throw new BusinessException(40404,"Dispatch slot was not found.");return slotView(s);}
 @Transactional public SlotLockResult lock(SlotLockCommand c){DispatchSlot s=slots.selectById(c.slotId());if(s==null||!s.getTechnicianId().equals(c.technicianId()))throw new BusinessException(40901,"This visit window is no longer available.");if(s.getWorkDate().isBefore(LocalDate.now()))throw new BusinessException(40001,"Choose a future visit date.");String id=UUID.randomUUID().toString();LocalDateTime expiry=LocalDateTime.now().plusMinutes(15);if(slots.lock(c.slotId(),c.ticketId(),id,expiry)==0)throw new BusinessException(40901,"This visit window has just been taken.");return new SlotLockResult(id,expiry.atZone(ZoneId.systemDefault()).toInstant(),slot(c.slotId()));}
 @Transactional public SlotView confirm(SlotConfirmCommand c){if(slots.confirm(c.slotId(),c.lockId(),c.ticketId())==0)throw new BusinessException(40901,"The slot lock expired before the booking was confirmed.");return slot(c.slotId());}
 @Transactional public SlotView release(SlotReleaseCommand c){int changed=slots.release(c.slotId(),c.lockId(),c.ticketId());if(changed==0){DispatchSlot current=slots.selectById(c.slotId());if(current!=null&&"OPEN".equals(current.getState()))return slotView(current);throw new BusinessException(40901,"The slot could not be released because its lock no longer matches.");}return slot(c.slotId());}
 public String port(){return port;}
 public List<TechnicianView> allTechnicians(){return technicians.selectList(new QueryWrapper<Technician>().orderByAsc("id")).stream().map(this::techView).toList();}
 @Scheduled(fixedDelay=60000) public void expireLocks(){slots.expire(LocalDateTime.now());}
 private TechnicianView techView(Technician t){return new TechnicianView(t.getId(),t.getDisplayName(),csv(t.getZoneCodes()),csv(t.getCertifications()),t.getRating(),t.getDailyCap());}
 private SlotView slotView(DispatchSlot s){return new SlotView(s.getId(),s.getTechnicianId(),s.getWorkDate(),s.getTimeWindow(),s.getState(),s.getLockId(),s.getLockExpiresAt()==null?null:s.getLockExpiresAt().atZone(ZoneId.systemDefault()).toInstant(),s.getTicketId());}
 private static List<String> csv(String s){return s==null||s.isBlank()?List.of():Arrays.stream(s.split(",")).map(String::trim).toList();}
}
