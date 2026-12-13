package com.shipmentplatform.yourapp.returns.repository;

import com.shipmentplatform.yourapp.returns.model.Claim;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.mongodb.repository.MongoRepository;

public interface ClaimRepository extends MongoRepository<Claim, Long> {

    Page<Claim> findByFiledByUserId(Long filedByUserId, Pageable pageable);

    Page<Claim> findByMerchantId(Long merchantId, Pageable pageable);
}