package com.fixflow.ticket.service;

import com.fixflow.common.api.ApiResponse;
import com.fixflow.common.dto.Contracts.*;
import com.fixflow.ticket.client.*;
import com.fixflow.ticket.mapper.*;
import com.fixflow.ticket.model.*;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.test.util.ReflectionTestUtils;
import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.List;
import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.*;
import static org.mockito.Mockito.*;

class TicketRecoveryTest {
    RepairTicketMapper tickets; TicketEventMapper events; CustomerClient customer;
    TechnicianClient technician; PartsClient parts; TicketService service;
    @BeforeEach void setup(){
        tickets=mock(RepairTicketMapper.class);events=mock(TicketEventMapper.class);
        customer=mock(CustomerClient.class);technician=mock(TechnicianClient.class);parts=mock(PartsClient.class);
        service=new TicketService(tickets,events,mock(TicketInvoiceMapper.class),customer,technician,parts);
        ReflectionTestUtils.setField(service,"diagnosticFee",new BigDecimal("60.00"));
    }
    RepairTicket ticket(){RepairTicket t=new RepairTicket();t.setId(41L);t.setCustomerId(4L);t.setApplianceId(1L);t.setActiveApplianceId(1L);t.setDiagnosticFee(new BigDecimal("60.00"));t.setState("DRAFT");t.setCreatedAt(LocalDateTime.now().minusMinutes(20));return t;}
    @Test void overdueSlaCreditsExactlyOnce(){
        RepairTicket t=ticket();t.setState("SCHEDULED");t.setSlaDeadline(LocalDateTime.now().minusHours(3));t.setCreditIssued(false);
        when(tickets.selectList(any())).thenReturn(List.of(t));
        when(customer.credit(any())).thenReturn(ApiResponse.ok(new HoldView(1,4,41,new BigDecimal("60.00"),"CREDITED",new BigDecimal("2460.00"))));
        service.scanSlaBreaches();service.scanSlaBreaches();
        assertTrue(t.getSlaBreached());assertTrue(t.getCreditIssued());
        verify(customer,times(1)).credit(argThat(c->c.amount().compareTo(new BigDecimal("60.00"))==0&&c.ticketId()==41));
    }
    @Test void failedCreditIsRetriedAndNotMarkedAsIssued(){
        RepairTicket t=ticket();t.setCreditIssued(false);when(tickets.selectList(any())).thenReturn(List.of(t));
        when(customer.credit(any())).thenThrow(new RuntimeException("Provider offline"));
        service.scanSlaBreaches();assertFalse(t.getCreditIssued());verify(tickets,never()).updateById(any(RepairTicket.class));
    }
    @Test void expiredDraftReleasesResourcesByTicketEvenWhenRemoteResponseWasLost(){
        RepairTicket t=ticket();when(tickets.staleDrafts(any())).thenReturn(List.of(t));
        when(technician.releaseTicket(41)).thenReturn(ApiResponse.ok(1));when(parts.releaseTicket(41)).thenReturn(ApiResponse.ok(1));
        when(customer.release(any())).thenReturn(ApiResponse.ok(new HoldView(1,4,41,BigDecimal.ZERO,"RELEASED",new BigDecimal("2400"))));
        service.cleanStaleDrafts();assertEquals("CANCELLED",t.getState());assertNull(t.getActiveApplianceId());
        verify(technician).releaseTicket(41);verify(parts).releaseTicket(41);verify(customer).release(argThat(c->c.ticketId()==41));
    }
    @Test void unavailableProviderLeavesDraftForLaterCompensationRetry(){
        RepairTicket t=ticket();when(tickets.staleDrafts(any())).thenReturn(List.of(t));
        when(technician.releaseTicket(41)).thenReturn(ApiResponse.ok(1));when(parts.releaseTicket(41)).thenThrow(new RuntimeException("Provider offline"));
        service.cleanStaleDrafts();assertEquals("DRAFT",t.getState());assertEquals(1L,t.getActiveApplianceId());verify(tickets,never()).updateById(any(RepairTicket.class));
    }
}
