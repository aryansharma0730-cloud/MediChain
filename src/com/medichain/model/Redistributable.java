package com.medichain.model;

public interface Redistributable {

    boolean isEligibleForTransfer();

    double calculateTransferDiscount();
}
