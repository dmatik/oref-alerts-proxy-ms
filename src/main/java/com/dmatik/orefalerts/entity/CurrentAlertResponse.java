package com.dmatik.orefalerts.entity;

public record CurrentAlertResponse(
        Boolean alert,
        CurrentAlert current
) {
}
