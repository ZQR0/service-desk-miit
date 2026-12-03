package ru.miit.servicedesk.requests.entity;

import java.time.OffsetDateTime;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.FetchType;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.Table;
import ru.miit.servicedesk.users.UserEntity;

@Entity
@Table(name = "request_status_history")
public class RequestStatusHistoryEntity {
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "request_id", nullable = false)
    private RequestEntity request;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "from_status_id")
    private RequestStatusEntity fromStatus;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "to_status_id", nullable = false)
    private RequestStatusEntity toStatus;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "changed_by", nullable = false)
    private UserEntity changedBy;

    @Column(name = "changed_at", nullable = false)
    private OffsetDateTime changedAt;

    @Column(name = "reason", columnDefinition = "text")
    private String reason;

    public Long getId() { return id; }
    public void setId(Long id) { this.id = id; }
    public RequestEntity getRequest() { return request; }
    public void setRequest(RequestEntity request) { this.request = request; }
    public RequestStatusEntity getFromStatus() { return fromStatus; }
    public void setFromStatus(RequestStatusEntity fromStatus) { this.fromStatus = fromStatus; }
    public RequestStatusEntity getToStatus() { return toStatus; }
    public void setToStatus(RequestStatusEntity toStatus) { this.toStatus = toStatus; }
    public UserEntity getChangedBy() { return changedBy; }
    public void setChangedBy(UserEntity changedBy) { this.changedBy = changedBy; }
    public OffsetDateTime getChangedAt() { return changedAt; }
    public void setChangedAt(OffsetDateTime changedAt) { this.changedAt = changedAt; }
    public String getReason() { return reason; }
    public void setReason(String reason) { this.reason = reason; }
}
