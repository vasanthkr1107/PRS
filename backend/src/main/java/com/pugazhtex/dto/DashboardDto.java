package com.pugazhtex.dto;

import java.math.BigDecimal;

public class DashboardDto {

    public static class DashboardStatsResponse {
        private long totalMembers;
        private long totalProducts;
        private long totalCategories;
        private long totalOrders;
        private long pendingOrders;
        private long confirmedOrders;
        private long processingOrders;
        private long completedOrders;
        private long cancelledOrders;
        private BigDecimal totalRevenue;
        private long totalEnquiries;
        private long unansweredEnquiries;

        public DashboardStatsResponse() {}

        public long getTotalMembers() { return totalMembers; }
        public void setTotalMembers(long totalMembers) { this.totalMembers = totalMembers; }

        public long getTotalProducts() { return totalProducts; }
        public void setTotalProducts(long totalProducts) { this.totalProducts = totalProducts; }

        public long getTotalCategories() { return totalCategories; }
        public void setTotalCategories(long totalCategories) { this.totalCategories = totalCategories; }

        public long getTotalOrders() { return totalOrders; }
        public void setTotalOrders(long totalOrders) { this.totalOrders = totalOrders; }

        public long getPendingOrders() { return pendingOrders; }
        public void setPendingOrders(long pendingOrders) { this.pendingOrders = pendingOrders; }

        public long getConfirmedOrders() { return confirmedOrders; }
        public void setConfirmedOrders(long confirmedOrders) { this.confirmedOrders = confirmedOrders; }

        public long getProcessingOrders() { return processingOrders; }
        public void setProcessingOrders(long processingOrders) { this.processingOrders = processingOrders; }

        public long getCompletedOrders() { return completedOrders; }
        public void setCompletedOrders(long completedOrders) { this.completedOrders = completedOrders; }

        public long getCancelledOrders() { return cancelledOrders; }
        public void setCancelledOrders(long cancelledOrders) { this.cancelledOrders = cancelledOrders; }

        public BigDecimal getTotalRevenue() { return totalRevenue; }
        public void setTotalRevenue(BigDecimal totalRevenue) { this.totalRevenue = totalRevenue; }

        public long getTotalEnquiries() { return totalEnquiries; }
        public void setTotalEnquiries(long totalEnquiries) { this.totalEnquiries = totalEnquiries; }

        public long getUnansweredEnquiries() { return unansweredEnquiries; }
        public void setUnansweredEnquiries(long unansweredEnquiries) { this.unansweredEnquiries = unansweredEnquiries; }
    }
}
