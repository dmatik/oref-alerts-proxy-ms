package com.dmatik.orefalerts.entity;

import java.util.List;

public record HistoryResponse(
        List<HistoryItem> history
) {
}
