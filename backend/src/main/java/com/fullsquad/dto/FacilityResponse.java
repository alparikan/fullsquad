package com.fullsquad.dto;

import com.fullsquad.entity.Facility;

import java.time.LocalTime;

public record FacilityResponse(Long id, String name, String address, LocalTime opensAt, LocalTime closesAt) {

    public static FacilityResponse from(Facility f) {
        return new FacilityResponse(f.getId(), f.getName(), f.getAddress(), f.getOpensAt(), f.getClosesAt());
    }
}
