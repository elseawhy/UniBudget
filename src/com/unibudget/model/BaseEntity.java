package com.unibudget.model;

import java.time.LocalDateTime;

/**
 * Abstract superclass for soft-deletable database entities in UniBudget.
 */
public abstract class BaseEntity {

    private boolean deleted;
    private LocalDateTime deletedAt;

    public abstract int getEntityId();

    public boolean isDeleted() {
        return deleted;
    }

    public void setDeleted(boolean deleted) {
        this.deleted = deleted;
    }

    public LocalDateTime getDeletedAt() {
        return deletedAt;
    }

    public void setDeletedAt(LocalDateTime deletedAt) {
        this.deletedAt = deletedAt;
    }
}
