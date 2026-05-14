package com.support.tickets.service;

import org.springframework.stereotype.Service;

@Service
public class PriorityService {

    // Automatically compute priority based on issue type and customer tier
    public String computePriority(String issueType, String customerTier) {

        // PREMIUM customers always get HIGH priority
        if ("PREMIUM".equalsIgnoreCase(customerTier)) {
            return "HIGH";
        }

        // TECHNICAL issues are always HIGH regardless of tier
        if ("TECHNICAL".equalsIgnoreCase(issueType)) {
            return "HIGH";
        }

        // BILLING issues are MEDIUM by default
        if ("BILLING".equalsIgnoreCase(issueType)) {
            return "MEDIUM";
        }

        // Everything else is LOW
        return "LOW";
    }
}