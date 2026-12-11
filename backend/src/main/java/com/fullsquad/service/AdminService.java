package com.fullsquad.service;

import com.fullsquad.dto.*;
import com.fullsquad.entity.Facility;
import com.fullsquad.entity.Feature;
import com.fullsquad.entity.Pitch;
import com.fullsquad.exception.BadRequestException;
import com.fullsquad.exception.ConflictException;
import com.fullsquad.exception.NotFoundException;
import com.fullsquad.repository.BookingRepository;
import com.fullsquad.repository.FacilityRepository;
import com.fullsquad.repository.FeatureRepository;
import com.fullsquad.repository.PitchRepository;
import org.springframework.data.domain.Pageable;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.HashSet;
import java.util.List;

/** CRUD operations that only administrators may use. */
@Service
public class AdminService {

    private final FacilityRepository facilityRepository;
    private final PitchRepository pitchRepository;
    private final FeatureRepository featureRepository;
    private final BookingRepository bookingRepository;
    private final BookingMapper mapper;

    public AdminService(FacilityRepository facilityRepository, PitchRepository pitchRepository,
                        FeatureRepository featureRepository, BookingRepository bookingRepository,
                        BookingMapper mapper) {
        this.facilityRepository = facilityRepository;
        this.pitchRepository = pitchRepository;
        this.featureRepository = featureRepository;
        this.bookingRepository = bookingRepository;
        this.mapper = mapper;
    }

    // ---------- facilities ----------

    @Transactional
    public FacilityResponse createFacility(FacilityRequest req) {
        Facility f = new Facility();
        applyFacility(f, req);
        return FacilityResponse.from(facilityRepository.save(f));
    }

    @Transactional
    public FacilityResponse updateFacility(Long id, FacilityRequest req) {
        Facility f = facilityRepository.findById(id).orElseThrow(() -> new NotFoundException("Facility not found"));
        applyFacility(f, req);
        return FacilityResponse.from(f);
    }

    private void applyFacility(Facility f, FacilityRequest req) {
        if (!req.closesAt().isAfter(req.opensAt())) {
            throw new BadRequestException("Closing time must be after opening time");
        }
        f.setName(req.name());
        f.setAddress(req.address());
        f.setOpensAt(req.opensAt());
        f.setClosesAt(req.closesAt());
    }

    @Transactional
    public void deleteFacility(Long id) {
        Facility f = facilityRepository.findById(id).orElseThrow(() -> new NotFoundException("Facility not found"));
        if (!f.getPitches().isEmpty()) {
            throw new ConflictException("Facility still has pitches");
        }
        facilityRepository.delete(f);
    }

    // ---------- pitches ----------

    @Transactional(readOnly = true)
    public List<PitchResponse> allPitches() {
        return pitchRepository.findAllWithDetails().stream().map(PitchResponse::from).toList();
    }

    @Transactional
    public PitchResponse createPitch(PitchRequest req) {
        Pitch p = new Pitch();
        applyPitch(p, req);
        return PitchResponse.from(pitchRepository.save(p));
    }

    @Transactional
    public PitchResponse updatePitch(Long id, PitchRequest req) {
        Pitch p = pitchRepository.findById(id).orElseThrow(() -> new NotFoundException("Pitch not found"));
        applyPitch(p, req);
        return PitchResponse.from(p);
    }

    private void applyPitch(Pitch p, PitchRequest req) {
        Facility facility = facilityRepository.findById(req.facilityId())
                .orElseThrow(() -> new NotFoundException("Facility not found"));
        p.setFacility(facility);
        p.setName(req.name());
        p.setFormat(req.format());
        p.setPricePerHour(req.pricePerHour());
        p.setActive(req.active());
        List<Long> ids = req.featureIds() == null ? List.of() : List.copyOf(req.featureIds());
        p.setFeatures(new HashSet<>(featureRepository.findAllById(ids)));
    }

    /** Pitches with bookings are only deactivated, so that booking history is kept. */
    @Transactional
    public void deactivatePitch(Long id) {
        Pitch p = pitchRepository.findById(id).orElseThrow(() -> new NotFoundException("Pitch not found"));
        p.setActive(false);
    }

    // ---------- features ----------

    @Transactional
    public FeatureResponse createFeature(FeatureRequest req) {
        if (featureRepository.existsByName(req.name())) {
            throw new ConflictException("Feature already exists");
        }
        return FeatureResponse.from(featureRepository.save(new Feature(req.name())));
    }

    @Transactional
    public void deleteFeature(Long id) {
        Feature f = featureRepository.findById(id).orElseThrow(() -> new NotFoundException("Feature not found"));
        f.getPitches().forEach(p -> p.getFeatures().remove(f));
        featureRepository.delete(f);
    }

    // ---------- bookings ----------

    /** Pagination + sorting with Spring Data: e.g. page=0, size=10, sort=startTime,desc */
    @Transactional(readOnly = true)
    public PageResponse<BookingResponse> bookingsPage(Pageable pageable) {
        return PageResponse.from(bookingRepository.findAll(pageable).map(mapper::toResponse));
    }

    @Transactional(readOnly = true)
    public List<BookingResponse> bookings(Long pitchId, LocalDate from, LocalDate to) {
        // a missing date means "no limit": a very early / very late date is used instead of null
        LocalDateTime start = from == null ? LocalDateTime.of(2000, 1, 1, 0, 0) : from.atStartOfDay();
        LocalDateTime end = to == null ? LocalDateTime.of(2100, 1, 1, 0, 0) : to.plusDays(1).atStartOfDay();
        return bookingRepository.findStartingBetween(start, end).stream()
                .filter(b -> pitchId == null || b.getPitch().getId().equals(pitchId))
                .map(mapper::toResponse)
                .toList();
    }
}
