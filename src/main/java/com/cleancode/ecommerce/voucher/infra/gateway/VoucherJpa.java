package com.cleancode.ecommerce.voucher.infra.gateway;

import java.util.Optional;

import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import com.cleancode.ecommerce.voucher.infra.persistence.VoucherEntity;

public interface VoucherJpa extends JpaRepository<VoucherEntity, String>{

	Page<VoucherEntity> findByCustomerIdAndActiveTrue(String id, Pageable pageable);

    Optional<VoucherEntity> findByVoucherId(String voucherId);

	@Modifying
	@Query("UPDATE VoucherEntity v SET v.active = false WHERE v.voucherId = :voucherId "
			+ "AND v.active = true AND v.discount >= :totalAmount")
	int consumeIfApplicable(@Param("voucherId") String voucherId, @Param("totalAmount") java.math.BigDecimal totalAmount);
}
