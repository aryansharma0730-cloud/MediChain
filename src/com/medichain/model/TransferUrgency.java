package com.medichain.model;

public enum TransferUrgency {
    EMERGENCY(1, "Critical patient demand / Zero stock emergency"),
    ROUTINE(2, "Routine inventory rebalancing / Surplus clearance");

    private final int priorityWeight;
    private final String description;

    TransferUrgency(int priorityWeight, String description) {
        this.priorityWeight = priorityWeight;
        this.description = description;
    }

    public int getPriorityWeight() {
        return priorityWeight;
    }

    public String getDescription() {
        return description;
    }
}
