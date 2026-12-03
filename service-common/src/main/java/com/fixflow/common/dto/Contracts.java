package com.fixflow.common.dto;

import java.math.BigDecimal;
import java.time.Instant;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.List;

public final class Contracts {
    private Contracts() {}
    public record LoginRequest(String phone, String password) {}
    public record RegisterRequest(String fullName, String phone, String password, String zoneCode, String postcode, String addressLine) {}
    public record AccountView(long id, String fullName, String phoneMasked, String role, BigDecimal balance, Long technicianId) {}
    public record LoginResult(String token, long expiresInSeconds, AccountView account) {}
    public record AddressView(long id, String zoneCode, String postcode, String line, String contactName, String phoneMasked) {}
    public record ApplianceView(long id, long accountId, long addressId, String category, String brand, String model, String serialNumber, AddressView address) {}
    public record ApplianceRegistration(String category, String brand, String model, String serialNumber, long addressId) {}
    public record HoldCommand(long accountId, long ticketId, BigDecimal amount, String type) {}
    public record HoldView(long id, long accountId, long ticketId, BigDecimal amount, String state, BigDecimal availableBalance) {}
    public record CaptureCommand(long accountId, long ticketId, BigDecimal amount) {}
    public record ReleaseCommand(long accountId, long ticketId, String reason) {}
    public record CreditCommand(long accountId, long ticketId, BigDecimal amount, String reason) {}
    public record CustomerBundle(AccountView customer, ApplianceView appliance) {}

    public record CandidateQuery(String zoneCode, String category, LocalDate date) {}
    public record TechnicianView(long id, String name, List<String> zones, List<String> certifications, double rating, int dailyCap) {}
    public record SlotView(long id, long technicianId, LocalDate workDate, String window, String state, String lockId, Instant expiresAt, Long ticketId) {}
    public record CandidateView(TechnicianView technician, List<SlotView> openSlots) {}
    public record SlotLockCommand(long technicianId, long slotId, long ticketId) {}
    public record SlotLockResult(String lockId, Instant expiresAt, SlotView slot) {}
    public record SlotReleaseCommand(long slotId, String lockId, long ticketId) {}
    public record SlotConfirmCommand(long slotId, String lockId, long ticketId) {}

    public record PartQuote(String code, String name, String category, BigDecimal basePrice, BigDecimal markupPercent, BigDecimal unitPrice, int availableStock, LocalDate expectedArrivalDate) {}
    public record MarkupCommand(BigDecimal markupPercent) {}
    public record GovernanceProbe(String capability, List<String> observations, String message) {}
    public record ReservationCommand(String code, long ticketId, int quantity, String warehouse) {}
    public record ReservationView(long id, String code, long ticketId, int quantity, String state, String warehouse, BigDecimal unitPrice) {}
    public record ReservationAction(long reservationId, long ticketId, String action) {}

    public record BookingRequest(long applianceId, String faultCode, String description, String priority, LocalDate serviceDate, String timeWindow, long technicianId, String partCode, String idempotencyKey, BigDecimal priceCap, Long reworkParentId, Long customerId) {}
    public record TicketCreated(long id, String state, String message, BigDecimal estimatedTotal, LocalDateTime slaDeadline) {}
    public record TicketRow(long id, String ticketNumber, String customerName, String appliance, String zoneCode, String technicianName, LocalDate serviceDate, String timeWindow, String priority, String state, BigDecimal estimate, LocalDateTime slaDeadline, boolean slaBreached) {}
    public record TimelineEvent(String state, String label, String note, LocalDateTime at, String actor) {}
    public record InvoiceView(long id, long ticketId, BigDecimal diagnosticFee, BigDecimal labour, BigDecimal parts, BigDecimal credit, BigDecimal total, LocalDate warrantyUntil) {}
    public record TicketDetail(long id, String ticketNumber, long customerId, String customerName, String phoneMasked, AddressView address, ApplianceView appliance, TechnicianView technician, SlotView slot, PartQuote part, ReservationView reservation, String state, String priority, String faultCode, String description, String diagnosis, BigDecimal diagnosticFee, BigDecimal estimate, BigDecimal quote, BigDecimal priceCap, BigDecimal cancellationFee, LocalDateTime slaDeadline, LocalDateTime dispatchAt, LocalDateTime completedAt, Long reworkParentId, HoldView authorization, InvoiceView invoice, List<TimelineEvent> timeline, LocalDate serviceDate, String timeWindow, BigDecimal labourAmount, String failureMessage) {}
    public record DiagnosisRequest(String diagnosis, BigDecimal labour, String partCode) {}
    public record ApprovalRequest(boolean approved, String reason) {}
    public record RescheduleRequest(LocalDate serviceDate, long technicianId, String timeWindow) {}
    public record CompletionRequest(BigDecimal labour, String workSummary) {}
    public record CancellationResult(long ticketId, String state, BigDecimal fee, String message) {}
}




