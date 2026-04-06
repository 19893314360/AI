package com.rental.system.common.util;

import com.rental.system.common.exception.BusinessException;
import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.LocalDate;
import java.time.temporal.ChronoUnit;

public final class RentAmountCalculator {

    private RentAmountCalculator() {
    }

    public static BigDecimal calculate(BigDecimal agreedRentAmount, String rentMode, LocalDate startDate, LocalDate endDate) {
        if (agreedRentAmount == null || startDate == null || endDate == null) {
            return BigDecimal.ZERO.setScale(2, RoundingMode.HALF_UP);
        }
        if (startDate.isAfter(endDate)) {
            throw new BusinessException("租金计算开始日期不能晚于结束日期");
        }

        long actualDays = ChronoUnit.DAYS.between(startDate, endDate) + 1;
        return switch (rentMode) {
            case "YEAR" -> agreedRentAmount
                .divide(BigDecimal.valueOf(365), 10, RoundingMode.HALF_UP)
                .multiply(BigDecimal.valueOf(actualDays))
                .setScale(2, RoundingMode.HALF_UP);
            case "MONTH" -> calculateMonthlyProratedAmount(agreedRentAmount, startDate, endDate);
            case "DAY" -> agreedRentAmount
                .multiply(BigDecimal.valueOf(actualDays))
                .setScale(2, RoundingMode.HALF_UP);
            default -> throw new BusinessException("暂不支持的成交计费方式: " + rentMode);
        };
    }

    private static BigDecimal calculateMonthlyProratedAmount(BigDecimal monthlyRent, LocalDate startDate, LocalDate endDate) {
        BigDecimal total = BigDecimal.ZERO;
        LocalDate cursor = startDate;
        while (!cursor.isAfter(endDate)) {
            LocalDate monthEnd = cursor.withDayOfMonth(cursor.lengthOfMonth());
            LocalDate segmentEnd = monthEnd.isBefore(endDate) ? monthEnd : endDate;
            long days = ChronoUnit.DAYS.between(cursor, segmentEnd) + 1;
            BigDecimal segmentAmount = monthlyRent
                .divide(BigDecimal.valueOf(cursor.lengthOfMonth()), 10, RoundingMode.HALF_UP)
                .multiply(BigDecimal.valueOf(days));
            total = total.add(segmentAmount);
            cursor = segmentEnd.plusDays(1);
        }
        return total.setScale(2, RoundingMode.HALF_UP);
    }
}
