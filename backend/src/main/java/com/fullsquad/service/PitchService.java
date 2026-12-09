package com.fullsquad.service;

import com.fullsquad.dto.FacilityResponse;
import com.fullsquad.dto.FeatureResponse;
import com.fullsquad.dto.PitchResponse;
import com.fullsquad.entity.PitchFormat;
import com.fullsquad.exception.BadRequestException;
import com.fullsquad.repository.BookingRepository;
import com.fullsquad.repository.FacilityRepository;
import com.fullsquad.repository.FeatureRepository;
import com.fullsquad.repository.PitchRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;
import java.util.List;

/** Public read-only queries: facilities, features and pitch search. */
@Service
public class PitchService {

    private final PitchRepository pitchRepository;
    private final FacilityRepository facilityRepository;
    private final FeatureRepository featureRepository;
    private final BookingRepository bookingRepository;

    public PitchService(PitchRepository pitchRepository, FacilityRepository facilityRepository,
                        FeatureRepository featureRepository, BookingRepository bookingRepository) {
        this.pitchRepository = pitchRepository;
        this.facilityRepository = facilityRepository;
        this.featureRepository = featureRepository;
        this.bookingRepository = bookingRepository;
    }

    /**
     * Searches active pitches. All parameters are optional. If both from and to are given,
     * only pitches that are free in that interval are returned.
     */
    @Transactional(readOnly = true)
    public List<PitchResponse> search(Long facilityId, PitchFormat format, String feature,
                                      LocalDateTime from, LocalDateTime to) {
        if (from != null && to != null && !to.isAfter(from)) {
            throw new BadRequestException("'to' must be after 'from'");
        }
        return pitchRepository.search(facilityId, format).stream()
                .filter(p -> feature == null || feature.isBlank()
                        || p.getFeatures().stream().anyMatch(f -> f.getName().equalsIgnoreCase(feature)))
                .filter(p -> from == null || to == null
                        || !bookingRepository.existsOverlapping(p.getId(), from, to))
                .map(PitchResponse::from)
                .toList();
    }

    @Transactional(readOnly = true)
    public List<FacilityResponse> facilities() {
        return facilityRepository.findAll().stream().map(FacilityResponse::from).toList();
    }

    @Transactional(readOnly = true)
    public List<FeatureResponse> features() {
        return featureRepository.findAll().stream().map(FeatureResponse::from).toList();
    }
}
