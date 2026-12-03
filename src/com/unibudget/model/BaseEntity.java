package com.unibudget.model;

import java.time.LocalDateTime;

/**
 * Abstract superclass for soft-deletable database entities in UniBudget.
 * A record is active when deletionTime is null and soft-deleted when deletionTime is set.
 */
public abstract class BaseEntity {

    private LocalDateTime creationTime;
    private LocalDateTime deletionTime;

    public abstract int getEntityId();

    public boolean isDeleted() {
        return deletionTime != null;
    }

    public LocalDateTime getCreationTime() {
        return creationTime;
    }

    public void setCreationTime(LocalDateTime creationTime) {
        this.creationTime = creationTime;
    }

    public LocalDateTime getDeletionTime() {
        return deletionTime;
    }

    public void setDeletionTime(LocalDateTime deletionTime) {
        this.deletionTime = deletionTime;
    }
}
