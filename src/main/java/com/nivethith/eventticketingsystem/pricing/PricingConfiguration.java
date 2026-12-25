package com.nivethith.eventticketingsystem.pricing;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

import java.time.Clock;
import java.util.Set;

@Configuration
public class PricingConfiguration {

    public PricingConfiguration(
            @Value("${ticket.pricing.variant:standard}") String pricingVariant) {
        if (!Set.of("standard", "early-bird").contains(pricingVariant)) {
            throw new IllegalStateException(
                    "Unsupported ticket.pricing.variant '" + pricingVariant +
                            "'. Supported values are 'standard' and 'early-bird'."
            );
        }
    }

    @Bean
    public Clock applicationClock() {
        return Clock.systemDefaultZone();
    }
}
