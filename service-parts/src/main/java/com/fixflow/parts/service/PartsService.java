package com.fixflow.parts.service;

import com.fixflow.common.api.BusinessException;
import com.fixflow.common.dto.Contracts.PartQuote;
import com.fixflow.common.dto.Contracts.ReservationAction;
import com.fixflow.common.dto.Contracts.ReservationCommand;
import com.fixflow.common.dto.Contracts.ReservationView;
import com.fixflow.parts.mapper.PartItemMapper;
import com.fixflow.parts.mapper.PartReservationMapper;
import com.fixflow.parts.model.PartItem;
import com.fixflow.parts.model.PartReservation;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.cloud.context.config.annotation.RefreshScope;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.Map;

@Service
@RefreshScope
public class PartsService {
    private final PartItemMapper items;
    private final PartReservationMapper reservations;
    private final PartPricingService pricing;

    @Value("${fixflow.parts.markup-percent:18.0}")
    private BigDecimal markup = new BigDecimal("18.0");

    public PartsService(PartItemMapper items, PartReservationMapper reservations, PartPricingService pricing) {
        this.items = items;
        this.reservations = reservations;
        this.pricing = pricing;
    }

    public PartQuote quote(String code) {
        PartItem item = requireItem(code);
        PartPricingService.Pricing price = pricing.pricing(code, markup);
        return new PartQuote(code, item.getName(), item.getCategory(), price.base(), price.markup(),
                price.unit(), item.getAvailableStock(),
                item.getAvailableStock() == 0 ? LocalDate.now().plusDays(5) : null);
    }

    public BigDecimal currentMarkup() {
        return markup;
    }

    @Transactional
    public ReservationView reserve(ReservationCommand command) {
        if (command.quantity() < 1) {
            throw new BusinessException(40001, "Reservation quantity must be at least one.");
        }
        PartReservation row = reservations.forTicket(command.ticketId(), command.code());
        if (row != null && "RESERVED".equals(row.getState())) {
            return view(row);
        }
        if (row != null && "CONSUMED".equals(row.getState())) {
            throw new BusinessException(40902, "This ticket already consumed its reservation.");
        }

        PartItem item = requireItem(command.code());
        PartPricingService.Pricing price = pricing.pricing(command.code(), markup);
        if (items.reserveStock(command.code(), command.quantity()) == 0) {
            throw new BusinessException(40902, "The required part is out of stock.");
        }

        if (row == null) {
            row = new PartReservation();
        }
        row.setPartCode(command.code());
        row.setTicketId(command.ticketId());
        row.setQuantity(command.quantity());
        row.setState("RESERVED");
        row.setWarehouse(command.warehouse() == null ? item.getWarehouse() : command.warehouse());
        row.setUnitPrice(price.unit());
        row.setCreatedAt(LocalDateTime.now());
        row.setConfirmedAt(null);
        if (row.getId() == null) {
            reservations.insert(row);
        } else {
            reservations.updateById(row);
        }
        return view(row);
    }

    @Transactional
    public ReservationView release(ReservationAction action) {
        PartReservation row = requireReservation(action);
        if ("RESERVED".equals(row.getState())) {
            items.releaseStock(row.getPartCode(), row.getQuantity());
            row.setState("RELEASED");
            reservations.updateById(row);
        }
        return view(row);
    }

    @Transactional
    public ReservationView confirm(ReservationAction action) {
        PartReservation row = requireReservation(action);
        if (!"RESERVED".equals(row.getState())) {
            throw new BusinessException(40902, "The reservation cannot be confirmed.");
        }
        if (row.getConfirmedAt() == null) {
            row.setConfirmedAt(LocalDateTime.now());
            reservations.updateById(row);
        }
        return view(row);
    }

    @Transactional
    public ReservationView consume(ReservationAction action) {
        PartReservation row = requireReservation(action);
        if ("CONSUMED".equals(row.getState())) {
            return view(row);
        }
        if (!"RESERVED".equals(row.getState()) || items.consumeStock(row.getPartCode(), row.getQuantity()) == 0) {
            throw new BusinessException(40902, "The reservation is not available to consume.");
        }
        row.setState("CONSUMED");
        reservations.updateById(row);
        return view(row);
    }

    public Map<String, Object> stock(String code) {
        PartItem item = requireItem(code);
        return Map.of("code", item.getCode(), "name", item.getName(), "available", item.getAvailableStock(),
                "reserved", item.getReservedCount(), "warehouse", item.getWarehouse());
    }

    private PartItem requireItem(String code) {
        PartItem item = items.byCode(code);
        if (item == null) {
            throw new BusinessException(40404, "Spare part was not found.");
        }
        return item;
    }

    private PartReservation requireReservation(ReservationAction action) {
        PartReservation row = reservations.selectById(action.reservationId());
        if (row == null || row.getTicketId() != action.ticketId()) {
            throw new BusinessException(40404, "Part reservation was not found.");
        }
        return row;
    }

    private ReservationView view(PartReservation row) {
        return new ReservationView(row.getId(), row.getPartCode(), row.getTicketId(), row.getQuantity(), row.getState(),
                row.getWarehouse(), row.getUnitPrice());
    }
}