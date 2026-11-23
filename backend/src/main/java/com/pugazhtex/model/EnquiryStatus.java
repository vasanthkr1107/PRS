package com.pugazhtex.model;

/**
 * Automated enquiry lifecycle statuses:
 * NEW     - New enquiry or customer follow-up awaiting admin attention.
 * REPLIED - Admin has replied; 7-day inactivity countdown started from lastAdminReplyAt.
 * CLOSED  - Permanently closed after 7 days without customer follow-up.
 */
public enum EnquiryStatus {
    NEW,
    REPLIED,
    CLOSED
}
