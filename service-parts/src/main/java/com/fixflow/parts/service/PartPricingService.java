package com.fixflow.parts.service;

import com.fixflow.common.api.BusinessException;
import com.fixflow.parts.mapper.PartItemMapper;
import com.fixflow.parts.model.PartItem;
import org.springframework.cache.annotation.Cacheable;
import org.springframework.stereotype.Service;

import java.math.BigDecimal;
import java.math.RoundingMode;

@Service
public class PartPricingService {
    private final PartItemMapper items;

    public PartPricingService(PartItemMapper items) {
        this.items = items;
    }

    @Cacheable(value = "part-pricing", key = "#code + ':' + #markupPercent")
    public Pricing pricing(String code, BigDecimal markupPercent) {
        PartItem item = items.byCode(code);
        if (item == null) {
            throw new BusinessException(40404, "Spare part was not found.");
        }
        BigDecimal markup = markupPercent == null ? BigDecimal.ZERO : markupPercent;
        BigDecimal unitPrice = item.getBasePrice()
                .multiply(BigDecimal.ONE.add(markup.divide(new BigDecimal("100"), 4, RoundingMode.HALF_UP)))
                .setScale(2, RoundingMode.HALF_UP);
        return new Pricing(item.getBasePrice(), markup, unitPrice);
    }

    public record Pricing(BigDecimal base, BigDecimal markup, BigDecimal unit) {
    }
}