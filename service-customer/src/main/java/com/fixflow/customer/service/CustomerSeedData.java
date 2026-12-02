package com.fixflow.customer.service;

import com.baomidou.mybatisplus.core.conditions.query.QueryWrapper; import com.fixflow.customer.mapper.*; import com.fixflow.customer.model.*;
import org.springframework.boot.ApplicationArguments; import org.springframework.boot.ApplicationRunner; import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder; import org.springframework.stereotype.Component;
import java.math.BigDecimal; import java.time.LocalDate; import java.time.LocalDateTime;

@Component public class CustomerSeedData implements ApplicationRunner {
 private final CustomerAccountMapper accounts; private final CustomerAddressMapper addresses; private final ApplianceMapper appliances; private final BCryptPasswordEncoder encoder=new BCryptPasswordEncoder();
 public CustomerSeedData(CustomerAccountMapper accounts,CustomerAddressMapper addresses,ApplianceMapper appliances){this.accounts=accounts;this.addresses=addresses;this.appliances=appliances;}
 @Override public void run(ApplicationArguments args){if(accounts.selectCount(new QueryWrapper<>())>0)return;
  create("13800000001","Dispatcher","DISPATCHER","0",null,null,null);
  create("13800000002","FixFlow Admin","ADMIN","0",null,null,null);
  create("13900000004","Property Manager","PROPERTY_MANAGER","5000","Zone B","200002","88 Service Road, Suite 3");
  long c1=create("13900000001","Mia Chen","CUSTOMER","2400","Zone A","100001","18 Willow Street, Apt 4");
  long c2=create("13900000002","Ethan Li","CUSTOMER","6800","Zone B","200002","88 Service Road");
  long c3=create("13900000003","Low Balance Demo","CUSTOMER","120","Zone A","100001","5 Cedar Lane");
  linkTech(create("13700000001","Alex Rivera","TECHNICIAN","0",null,null,null),1);linkTech(create("13700000002","Jordan Wu","TECHNICIAN","0",null,null,null),2);linkTech(create("13700000003","Sam Patel","TECHNICIAN","0",null,null,null),3);
  addAppliance(c1,"REFRIGERATION","Samsung","RF28T","FF-1001");addAppliance(c1,"LAUNDRY","LG","WM3600","FF-1002");addAppliance(c2,"KITCHEN","Bosch","SHPM78","FF-2001");addAppliance(c3,"REFRIGERATION","Haier","HRF15","FF-3001");
 }
 private long create(String phone,String name,String role,String balance,String zone,String postcode,String line){CustomerAccount a=new CustomerAccount();a.setPhone(phone);a.setPasswordHash(encoder.encode("FixFlow!23"));a.setFullName(name);a.setRole(role);a.setBalance(new BigDecimal(balance));a.setHeldBalance(BigDecimal.ZERO);a.setCreatedAt(LocalDateTime.now());accounts.insert(a);if(zone!=null){CustomerAddress ad=new CustomerAddress();ad.setAccountId(a.getId());ad.setZoneCode(zone);ad.setPostcode(postcode);ad.setLine(line);ad.setContactName(name);ad.setContactPhone(phone);addresses.insert(ad);}return a.getId();}
 private void linkTech(long accountId,long techId){CustomerAccount a=accounts.selectById(accountId);a.setTechnicianId(techId);accounts.updateById(a);}
 private void addAppliance(long account,String category,String brand,String model,String serial){CustomerAddress ad=addresses.selectOne(new QueryWrapper<CustomerAddress>().eq("account_id",account).last("LIMIT 1"));RegisteredAppliance a=new RegisteredAppliance();a.setAccountId(account);a.setAddressId(ad.getId());a.setCategory(category);a.setBrand(brand);a.setModel(model);a.setSerialNumber(serial);a.setInstallDate(LocalDate.now().minusYears(2));appliances.insert(a);}
}

