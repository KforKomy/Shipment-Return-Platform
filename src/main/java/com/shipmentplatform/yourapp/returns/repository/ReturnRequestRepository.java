package com.shipmentplatform.yourapp.returns.repository;

import com.shipmentplatform.yourapp.returns.model.ReturnRequest;
import com.shipmentplatform.yourapp.returns.model.enums.ReturnStatus;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.mongodb.repository.MongoRepository;

public interface ReturnRequestRepository extends MongoRepository<ReturnRequest, Long> {

    Page<ReturnRequest> findByRequestedByUserId(Long requestedByUserId, Pageable pageable);

    Page<ReturnRequest> findByMerchantId(Long merchantId, Pageable pageable);

    boolean existsByOriginalShipmentIdAndStatus(Long originalShipmentId, ReturnStatus status);
}