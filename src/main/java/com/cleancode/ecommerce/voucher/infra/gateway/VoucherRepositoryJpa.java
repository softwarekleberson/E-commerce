package com.cleancode.ecommerce.voucher.infra.gateway;

import java.util.Optional;

import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.stereotype.Repository;
import org.springframework.transaction.annotation.Transactional;

import com.cleancode.ecommerce.voucher.domain.Voucher;
import com.cleancode.ecommerce.voucher.domain.repository.VoucherRepository;
import com.cleancode.ecommerce.voucher.infra.mapper.VoucherMapper;
import com.cleancode.ecommerce.voucher.infra.persistence.VoucherEntity;

@Repository
public class VoucherRepositoryJpa implements VoucherRepository {

	private final VoucherJpa jpa;

	public VoucherRepositoryJpa(VoucherJpa jpa) {
		this.jpa = jpa;
	}

	@Override
	public void save(Voucher voucher) {
		VoucherEntity entity = VoucherMapper.toEntity(voucher);
		jpa.save(entity);
	}

	@Override
	public Page<Voucher> listAllVouche(String id, Pageable pageable) {
	    Page<VoucherEntity> entities = jpa.findByCustomerIdAndActiveTrue(id, pageable);

	    return entities.map(VoucherMapper::toDomain);
	}

	@Override
	public Optional<Voucher> listSingleVoucher(String voucherId) {
	    return jpa.findByVoucherId(voucherId)
	              .map(VoucherMapper::toDomain);
	}

	@Transactional
	@Override
	public boolean consumeVoucherIfApplicable(String voucherId, java.math.BigDecimal totalAmount) {
		return jpa.consumeIfApplicable(voucherId, totalAmount) == 1;
	}
}
