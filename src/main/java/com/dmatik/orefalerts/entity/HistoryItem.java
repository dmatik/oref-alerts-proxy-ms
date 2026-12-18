package com.dmatik.orefalerts.entity;

public record HistoryItem(
        String alertDate,
        String title,
        String data,
        int category
) {
}
