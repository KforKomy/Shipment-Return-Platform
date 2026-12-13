package com.shipmentplatform.yourapp.address.repository;

import com.shipmentplatform.yourapp.address.model.Address;
import com.shipmentplatform.yourapp.address.model.AddressType;
import org.springframework.data.mongodb.repository.MongoRepository;

import java.util.List;

public interface AddressRepository extends MongoRepository<Address, String> {

    List<Address> findByUserIdOrderByCreatedAtDesc(String userId);

    List<Address> findByUserIdAndAddressTypeOrderByCreatedAtDesc(String userId, AddressType addressType);

    List<Address> findAllByOrderByCreatedAtDesc();

    List<Address> findByAddressTypeOrderByCreatedAtDesc(AddressType addressType);
}
