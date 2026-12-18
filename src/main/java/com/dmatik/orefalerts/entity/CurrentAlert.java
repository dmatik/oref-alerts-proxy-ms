package com.dmatik.orefalerts.entity;

import java.util.List;

public record CurrentAlert(
        String id,
        String cat,
        String title,
        List<String> data,
        String desc
) {
}
