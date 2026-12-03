package com.fixflow.parts.service;

import com.fixflow.common.api.BusinessException;
import com.fixflow.common.dto.Contracts.ReservationAction;
import com.fixflow.common.dto.Contracts.ReservationCommand;
import com.fixflow.common.dto.Contracts.ReservationView;
import com.fixflow.parts.mapper.PartItemMapper;
import com.fixflow.parts.mapper.PartReservationMapper;
import com.fixflow.parts.model.PartItem;
import com.fixflow.parts.model.PartReservation;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import java.lang.reflect.Proxy;
import java.math.BigDecimal;

import static org.junit.jupiter.api.Assertions.*;

class PartsServiceTest {
    private PartItem currentItem;
    private PartReservation currentReservation;
    private int reserveResult;
    private int reserveCalls;
    private int releaseCalls;
    private int insertCalls;
    private int updateCalls;
    private PartsService service;

    @BeforeEach
    void setUp() {
        currentItem = item(4);
        currentReservation = null;
        reserveResult = 1;
        reserveCalls = 0;
        releaseCalls = 0;
        insertCalls = 0;
        updateCalls = 0;

        PartItemMapper items = proxy(PartItemMapper.class, (method, args) -> switch (method) {
            case "byCode", "locked" -> currentItem;
            case "reserveStock" -> { reserveCalls++; yield reserveResult; }
            case "releaseStock" -> { releaseCalls++; yield 1; }
            case "consumeStock" -> 1;
            default -> null;
        });

        PartReservationMapper reservations = proxy(PartReservationMapper.class, (method, args) -> switch (method) {
            case "forTicket", "selectById" -> currentReservation;
            case "insert" -> {
                insertCalls++;
                PartReservation inserted = (PartReservation) args[0];
                inserted.setId(9L);
                currentReservation = inserted;
                yield 1;
            }
            case "updateById" -> { updateCalls++; yield 1; }
            default -> null;
        });

        service = new PartsService(items, reservations, new PartPricingService(items));
    }

    @Test
    void reservesStockOnceAndReturnsExistingReservationForDuplicateRequest() {
        ReservationView first = service.reserve(new ReservationCommand("FRIDGE_COMPRESSOR", 51L, 1, null));
        currentReservation = reservation(9L, "FRIDGE_COMPRESSOR", 51L, 1, "RESERVED");

        ReservationView duplicate = service.reserve(new ReservationCommand("FRIDGE_COMPRESSOR", 51L, 1, null));

        assertEquals(9L, first.id());
        assertEquals("RESERVED", duplicate.state());
        assertEquals(1, reserveCalls);
        assertEquals(1, insertCalls);
    }

    @Test
    void rejectsOutOfStockWithoutCreatingReservation() {
        currentItem = item(0);
        reserveResult = 0;

        BusinessException ex = assertThrows(BusinessException.class,
                () -> service.reserve(new ReservationCommand("FRIDGE_CONTROL", 52L, 1, null)));

        assertEquals(40902, ex.getCode());
        assertEquals(1, reserveCalls);
        assertEquals(0, insertCalls);
    }

    @Test
    void releasesReservedStockOnlyOnce() {
        currentReservation = reservation(10L, "WASHER_PUMP", 53L, 2, "RESERVED");
        ReservationAction action = new ReservationAction(10L, 53L, "RELEASE");

        assertEquals("RELEASED", service.release(action).state());
        assertEquals("RELEASED", service.release(action).state());

        assertEquals(1, releaseCalls);
        assertEquals(1, updateCalls);
    }

    private static PartItem item(int stock) {
        PartItem item = new PartItem();
        item.setCode("FRIDGE_COMPRESSOR");
        item.setName("Compressor assembly");
        item.setCategory("REFRIGERATION");
        item.setBasePrice(new BigDecimal("420.00"));
        item.setAvailableStock(stock);
        item.setReservedCount(0);
        item.setWarehouse("Central Warehouse");
        return item;
    }

    private static PartReservation reservation(Long id, String code, Long ticketId, int quantity, String state) {
        PartReservation reservation = new PartReservation();
        reservation.setId(id);
        reservation.setPartCode(code);
        reservation.setTicketId(ticketId);
        reservation.setQuantity(quantity);
        reservation.setState(state);
        reservation.setUnitPrice(new BigDecimal("420.00"));
        reservation.setWarehouse("Central Warehouse");
        return reservation;
    }

    @SuppressWarnings("unchecked")
    private static <T> T proxy(Class<T> type, Invocation invocation) {
        return (T) Proxy.newProxyInstance(type.getClassLoader(), new Class<?>[]{type}, (proxy, method, args) -> {
            if (method.getDeclaringClass() == Object.class) {
                return switch (method.getName()) {
                    case "toString" -> type.getSimpleName() + " test proxy";
                    case "hashCode" -> System.identityHashCode(proxy);
                    case "equals" -> proxy == args[0];
                    default -> null;
                };
            }
            return invocation.call(method.getName(), args == null ? new Object[0] : args);
        });
    }

    @FunctionalInterface
    private interface Invocation {
        Object call(String method, Object[] args);
    }

    @Test
    void quoteAppliesConfiguredMarkupAndRoundsToCents() {
        var quote = service.quote("FRIDGE_COMPRESSOR");

        assertEquals(new BigDecimal("420.00"), quote.basePrice());
        assertEquals(new BigDecimal("18.0"), quote.markupPercent());
        assertEquals(new BigDecimal("495.60"), quote.unitPrice());
    }
}
