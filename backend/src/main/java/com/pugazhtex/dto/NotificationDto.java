package com.pugazhtex.dto;

import com.pugazhtex.model.Notification;

import java.time.LocalDateTime;

public class NotificationDto {
    private Long id;
    private String type;
    private String recipient;
    private String subject;
    private String content;
    private String status;
    private String provider;
    private String referenceId;
    private LocalDateTime createdAt;

    public NotificationDto() {}

    public NotificationDto(Notification n) {
        this.id = n.getId();
        this.type = n.getType();
        this.recipient = n.getRecipient();
        this.subject = n.getSubject();
        this.content = n.getContent();
        this.status = n.getStatus();
        this.provider = n.getProvider();
        this.referenceId = n.getReferenceId();
        this.createdAt = n.getCreatedAt();
    }

    public Long getId() { return id; }
    public String getType() { return type; }
    public String getRecipient() { return recipient; }
    public String getSubject() { return subject; }
    public String getContent() { return content; }
    public String getStatus() { return status; }
    public String getProvider() { return provider; }
    public String getReferenceId() { return referenceId; }
    public LocalDateTime getCreatedAt() { return createdAt; }
}
