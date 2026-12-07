package com.munchly.delivery;

import java.util.List;
import org.springframework.boot.CommandLineRunner;
import org.springframework.stereotype.Component;

@Component
public class PartnerSeeder implements CommandLineRunner {

    private final PartnerRepository repository;

    public PartnerSeeder(PartnerRepository repository) {
        this.repository = repository;
    }

    @Override
    public void run(String... args) {
        if (repository.count() > 0) {
            return;
        }
        repository.saveAll(List.of(
                new DeliveryPartner(null, "Ravi Kumar", "Bike", 4.8),
                new DeliveryPartner(null, "Sneha Patil", "Scooter", 4.9),
                new DeliveryPartner(null, "Imran Shaikh", "Bike", 4.7),
                new DeliveryPartner(null, "Anita Deshmukh", "Scooter", 4.8),
                new DeliveryPartner(null, "Karan Mehta", "Bike", 4.6),
                new DeliveryPartner(null, "Joseph D'Souza", "Scooter", 4.9)));
    }
}
