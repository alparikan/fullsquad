package com.fullsquad.dto;

import com.fullsquad.entity.Feature;
import com.fullsquad.entity.Pitch;

import java.math.BigDecimal;
import java.util.List;

public record PitchResponse(Long id, String name, String format, int maxPlayers, BigDecimal pricePerHour,
                            boolean active, boolean hasPhoto, Long facilityId, String facilityName,
                            String address, List<String> features) {

    public static PitchResponse from(Pitch p) {
        List<String> features = p.getFeatures().stream().map(Feature::getName).sorted().toList();
        return new PitchResponse(p.getId(), p.getName(), p.getFormat().name(), p.getFormat().getMaxPlayers(),
                p.getPricePerHour(), p.isActive(), p.getPhotoPath() != null,
                p.getFacility().getId(), p.getFacility().getName(), p.getFacility().getAddress(), features);
    }
}
