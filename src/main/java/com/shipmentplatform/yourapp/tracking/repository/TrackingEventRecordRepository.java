package com.shipmentplatform.yourapp.tracking.repository;

import com.shipmentplatform.yourapp.tracking.model.TrackingEventRecord;
import org.springframework.data.mongodb.repository.MongoRepository;

import java.util.List;

public interface TrackingEventRecordRepository extends MongoRepository<TrackingEventRecord, String> {

    List<TrackingEventRecord> findByTrackingNumberOrderByEventTimestampAsc(String trackingNumber);
}
