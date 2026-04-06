package com.rental.system.modules.payment.service;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.rental.system.common.exception.BusinessException;
import com.rental.system.common.security.ManagementScopeService;
import com.rental.system.common.security.SecurityUtils;
import com.rental.system.modules.operationlog.service.OperationLogService;
import com.rental.system.modules.payment.dto.PaymentCreateRequest;
import com.rental.system.modules.payment.dto.PaymentRecordResponse;
import com.rental.system.modules.payment.entity.PaymentRecordEntity;
import com.rental.system.modules.payment.mapper.PaymentRecordMapper;
import com.rental.system.modules.receivable.entity.ReceivableItemEntity;
import com.rental.system.modules.receivable.service.ReceivableService;
import java.math.BigDecimal;
import java.time.LocalDateTime;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class PaymentService {

    private final PaymentRecordMapper paymentRecordMapper;
    private final ReceivableService receivableService;
    private final ManagementScopeService managementScopeService;
    private final OperationLogService operationLogService;

    public PaymentService(
        PaymentRecordMapper paymentRecordMapper,
        ReceivableService receivableService,
        ManagementScopeService managementScopeService,
        OperationLogService operationLogService
    ) {
        this.paymentRecordMapper = paymentRecordMapper;
        this.receivableService = receivableService;
        this.managementScopeService = managementScopeService;
        this.operationLogService = operationLogService;
    }

    @Transactional
    public PaymentRecordResponse create(PaymentCreateRequest request) {
        if (request.getPayAmount().compareTo(BigDecimal.ZERO) <= 0) {
            throw new BusinessException("收款金额必须大于 0");
        }

        ReceivableItemEntity receivable = receivableService.getByIdForUpdate(request.getReceivableItemId());
        if (receivable.getIsVoid() == 1) {
            throw new BusinessException("已作废的应收项不能收款");
        }
        String beforeReceivableJson = operationLogService.snapshot(receivable);

        BigDecimal currentAmountPaid = sumPaymentAmounts(receivable.getId());
        if (currentAmountPaid.compareTo(receivable.getAmountDue()) > 0) {
            throw new BusinessException("应收项已缴金额异常，请先核对收款记录");
        }

        BigDecimal remaining = receivable.getAmountDue().subtract(currentAmountPaid);
        if (request.getPayAmount().compareTo(remaining) > 0) {
            throw new BusinessException("收款金额不能大于剩余应缴金额");
        }

        PaymentRecordEntity entity = new PaymentRecordEntity();
        entity.setReceivableItemId(request.getReceivableItemId());
        entity.setPayDate(request.getPayDate() == null ? LocalDateTime.now() : request.getPayDate());
        entity.setPayAmount(request.getPayAmount());
        entity.setPayMethod(request.getPayMethod());
        entity.setRemark(request.getRemark());
        entity.setCreatedBy(SecurityUtils.getCurrentUser().id());
        paymentRecordMapper.insert(entity);

        BigDecimal newAmountPaid = sumPaymentAmounts(receivable.getId());
        receivableService.refreshPaidStatus(receivable, newAmountPaid);
        operationLogService.log("PAYMENT", entity.getId(), "CREATE", null, entity);
        operationLogService.logSnapshot("RECEIVABLE", receivable.getId(), "PAYMENT_APPLY", beforeReceivableJson, operationLogService.snapshot(receivable));

        return new PaymentRecordResponse(
            entity.getId(),
            entity.getReceivableItemId(),
            entity.getPayDate().toString(),
            entity.getPayAmount().stripTrailingZeros().toPlainString(),
            entity.getPayMethod(),
            entity.getRemark(),
            entity.getCreatedBy()
        );
    }

    @Transactional
    public void delete(Long paymentId) {
        PaymentRecordEntity payment = paymentRecordMapper.selectById(paymentId);
        if (payment == null) {
            throw new BusinessException("收款记录不存在");
        }
        ReceivableItemEntity accessibleReceivable = receivableService.getById(payment.getReceivableItemId());
        managementScopeService.getAccessibleRoom(accessibleReceivable.getRoomId());

        ReceivableItemEntity receivable = receivableService.getByIdForUpdate(payment.getReceivableItemId());
        String beforePaymentJson = operationLogService.snapshot(payment);
        String beforeReceivableJson = operationLogService.snapshot(receivable);
        paymentRecordMapper.deleteById(paymentId);

        BigDecimal recalculatedAmountPaid = sumPaymentAmounts(receivable.getId());
        receivableService.refreshPaidStatus(receivable, recalculatedAmountPaid);
        operationLogService.logSnapshot("PAYMENT", paymentId, "DELETE", beforePaymentJson, null);
        operationLogService.logSnapshot("RECEIVABLE", receivable.getId(), "PAYMENT_REVERT", beforeReceivableJson, operationLogService.snapshot(receivable));
    }

    private BigDecimal sumPaymentAmounts(Long receivableId) {
        return paymentRecordMapper.selectList(new LambdaQueryWrapper<PaymentRecordEntity>()
                .eq(PaymentRecordEntity::getReceivableItemId, receivableId))
            .stream()
            .map(PaymentRecordEntity::getPayAmount)
            .filter(amount -> amount != null)
            .reduce(BigDecimal.ZERO, BigDecimal::add);
    }
}
