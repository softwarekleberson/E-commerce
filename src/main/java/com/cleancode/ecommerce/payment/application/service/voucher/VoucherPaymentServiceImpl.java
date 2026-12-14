package com.cleancode.ecommerce.payment.application.service.voucher;

import java.math.BigDecimal;

import com.cleancode.ecommerce.payment.application.service.voucher.contract.VoucherAfterUseService;
import com.cleancode.ecommerce.payment.application.service.voucher.contract.VoucherPaymentService;
import com.cleancode.ecommerce.shared.kernel.exception.IllegalDomainException;
import com.cleancode.ecommerce.shared.kernel.exception.InvalidValueException;
import com.cleancode.ecommerce.shared.kernel.exception.VoucherNotFoundException;
import com.cleancode.ecommerce.voucher.domain.repository.VoucherRepository;
import org.springframework.transaction.annotation.Transactional;

public class VoucherPaymentServiceImpl implements VoucherPaymentService {

	private final VoucherRepository repository;
	private final VoucherAfterUseService voucherAfterUseService;

	public VoucherPaymentServiceImpl(VoucherRepository repository, VoucherAfterUseService voucherAfterUseService) {
		this.repository = repository;
		this.voucherAfterUseService = voucherAfterUseService;
	}

	@Override
	@Transactional
	public boolean voucherPayment(String voucherId, BigDecimal totalAmount) {
		
		if (voucherId == null || voucherId.isBlank()) {
			throw new VoucherNotFoundException("Voucher code must be provided");
		}
		
		var voucher = repository.listSingleVoucher(voucherId)
				.orElseThrow(() -> new IllegalDomainException("Voucher not found"));

		boolean applied = repository.consumeVoucherIfApplicable(voucherId, totalAmount);
		
		if(applied) {
			voucherAfterUseService.applyVoucherToPurchase(voucherId, totalAmount, voucher.getCustomerId().getValue(), voucher.getMessage().getMessage(), voucher.getTypeVoucher());
			return true;
		}
		
		return false;
	}

	@Override
	public BigDecimal valueVoucher(String voucherId) {
		if (voucherId == null || voucherId.isBlank()) {
			throw new InvalidValueException("Voucher code must be provided");
		}
		
		var voucher = repository.listSingleVoucher(voucherId)
				.orElseThrow(() -> new IllegalDomainException("Voucher not found"));

		return voucher.getDiscount().getDiscount();
	}
}
