package com.pugazhtex.service;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;

/**
 * Periodically scans REPLIED enquiries in MySQL and automatically closes those
 * with no customer follow-up for 7 days after the latest admin reply.
 * Runs independently of admin UI visits and uses an atomic SQL UPDATE safe across instances.
 */
@Component
public class EnquiryAutoCloseScheduler {

    private static final Logger log = LoggerFactory.getLogger(EnquiryAutoCloseScheduler.class);
    private final EnquiryService enquiryService;

    public EnquiryAutoCloseScheduler(EnquiryService enquiryService) {
        this.enquiryService = enquiryService;
    }

    @Scheduled(fixedDelayString = "${app.enquiry.auto-close-check-ms:300000}", initialDelayString = "${app.enquiry.auto-close-initial-delay-ms:30000}")
    public void runAutoCloseCheck() {
        try {
            int closed = enquiryService.closeExpiredRepliedEnquiries();
            if (closed > 0) {
                log.info("EnquiryAutoCloseScheduler closed {} expired enquiry/enquiries", closed);
            }
        } catch (Exception ex) {
            log.error("Error running EnquiryAutoCloseScheduler", ex);
        }
    }
}
