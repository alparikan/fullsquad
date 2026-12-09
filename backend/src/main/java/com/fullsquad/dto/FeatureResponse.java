package com.fullsquad.dto;

import com.fullsquad.entity.Feature;

public record FeatureResponse(Long id, String name) {

    public static FeatureResponse from(Feature f) {
        return new FeatureResponse(f.getId(), f.getName());
    }
}
