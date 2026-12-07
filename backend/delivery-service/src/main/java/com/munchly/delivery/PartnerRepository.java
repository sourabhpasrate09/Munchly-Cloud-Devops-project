package com.munchly.delivery;

import org.springframework.data.mongodb.repository.MongoRepository;

public interface PartnerRepository extends MongoRepository<DeliveryPartner, String> {
}
