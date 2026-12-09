package com.fullsquad.controller;

import com.fullsquad.dto.FacilityResponse;
import com.fullsquad.dto.FeatureResponse;
import com.fullsquad.dto.PitchResponse;
import com.fullsquad.dto.TimeSlot;
import com.fullsquad.entity.PitchFormat;
import com.fullsquad.service.PhotoService;
import com.fullsquad.service.PitchService;
import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.http.CacheControl;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.List;

@RestController
@RequestMapping("/api")
public class PitchController {

    private final PitchService pitchService;
    private final PhotoService photoService;

    public PitchController(PitchService pitchService, PhotoService photoService) {
        this.pitchService = pitchService;
        this.photoService = photoService;
    }

    @GetMapping("/facilities")
    public List<FacilityResponse> facilities() {
        return pitchService.facilities();
    }

    @GetMapping("/features")
    public List<FeatureResponse> features() {
        return pitchService.features();
    }

    /** Example: /api/pitches?format=SEVEN&feature=Floodlights&from=2026-12-10T20:00&to=2026-12-10T21:00 */
    @GetMapping("/pitches")
    public List<PitchResponse> search(
            @RequestParam(required = false) Long facilityId,
            @RequestParam(required = false) PitchFormat format,
            @RequestParam(required = false) String feature,
            @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE_TIME) LocalDateTime from,
            @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE_TIME) LocalDateTime to) {
        return pitchService.search(facilityId, format, feature, from, to);
    }

    /** Daily schedule of a pitch: already booked time slots, e.g. /api/pitches/1/booked-slots?date=2026-12-10 */
    @GetMapping("/pitches/{id}/booked-slots")
    public List<TimeSlot> bookedSlots(@PathVariable Long id,
                                      @RequestParam @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate date) {
        return pitchService.bookedSlots(id, date);
    }

    /** Non-JSON endpoint: returns the raw image bytes (image/jpeg or image/png). */
    @GetMapping("/pitches/{id}/photo")
    public ResponseEntity<byte[]> photo(@PathVariable Long id) {
        PhotoService.Photo photo = photoService.load(id);
        return ResponseEntity.ok()
                .contentType(photo.contentType())
                .cacheControl(CacheControl.noCache())
                .body(photo.bytes());
    }
}
