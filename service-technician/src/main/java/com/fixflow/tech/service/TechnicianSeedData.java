package com.fixflow.tech.service;

import com.baomidou.mybatisplus.core.conditions.query.QueryWrapper; import com.fixflow.tech.mapper.*; import com.fixflow.tech.model.*;
import org.springframework.boot.ApplicationArguments; import org.springframework.boot.ApplicationRunner; import org.springframework.stereotype.Component;
import java.time.LocalDate; import java.util.List;
@Component public class TechnicianSeedData implements ApplicationRunner {
 private final TechnicianMapper technicians; private final DispatchSlotMapper slots; private static final List<String> WINDOWS=List.of("09:00–11:00","11:00–13:00","13:00–15:00","15:00–17:00","17:00–19:00","19:00–21:00");
 public TechnicianSeedData(TechnicianMapper technicians,DispatchSlotMapper slots){this.technicians=technicians;this.slots=slots;}
 @Override public void run(ApplicationArguments args){if(technicians.selectCount(new QueryWrapper<>())==0){add("Alex Rivera","Zone A","REFRIGERATION,LAUNDRY",4.9);add("Jordan Wu","Zone A","REFRIGERATION",4.8);add("Sam Patel","Zone B","LAUNDRY,KITCHEN",4.9);}for(Technician t:technicians.selectList(new QueryWrapper<>()))for(int d=0;d<15;d++)for(String window:WINDOWS){DispatchSlot s=new DispatchSlot();s.setTechnicianId(t.getId());s.setWorkDate(LocalDate.now().plusDays(d));s.setTimeWindow(window);s.setState("OPEN");s.setVersion(0);if(slots.selectCount(new QueryWrapper<DispatchSlot>().eq("technician_id",t.getId()).eq("work_date",s.getWorkDate()).eq("time_window",window))==0){try{slots.insert(s);}catch(org.springframework.dao.DuplicateKeyException race){/* another replica seeded this slot */}}}}
 @org.springframework.scheduling.annotation.Scheduled(cron="0 5 0 * * *") public void extendSchedule(){run(null);}
 private void add(String name,String zones,String certifications,double rating){Technician t=new Technician();t.setDisplayName(name);t.setZoneCodes(zones);t.setCertifications(certifications);t.setRating(rating);t.setDailyCap(6);technicians.insert(t);}
}
