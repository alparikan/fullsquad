package com.fullsquad.controller;

import com.fullsquad.dto.*;
import com.fullsquad.service.AdminService;
import com.fullsquad.service.BookingService;
import com.fullsquad.service.ExportService;
import com.fullsquad.service.PhotoService;
import jakarta.validation.Valid;
import org.springdoc.core.annotations.ParameterObject;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort;
import org.springframework.data.web.PageableDefault;
import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.http.*;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.core.userdetails.UserDetails;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.multipart.MultipartFile;

import java.nio.charset.StandardCharsets;
import java.time.LocalDate;
import java.util.List;

/** Admin-only endpoints (protected in SecurityConfig: /api/admin/** requires ROLE_ADMIN). */
@RestController
@RequestMapping("/api/admin")
public class AdminController {

    private final AdminService adminService;
    private final BookingService bookingService;
    private final PhotoService photoService;
    private final ExportService exportService;

    public AdminController(AdminService adminService, BookingService bookingService,
                           PhotoService photoService, ExportService exportService) {
        this.adminService = adminService;
        this.bookingService = bookingService;
        this.photoService = photoService;
        this.exportService = exportService;
    }

    // ---------- facilities ----------

    @PostMapping("/facilities")
    @ResponseStatus(HttpStatus.CREATED)
    public FacilityResponse createFacility(@Valid @RequestBody FacilityRequest request) {
        return adminService.createFacility(request);
    }

    @PutMapping("/facilities/{id}")
    public FacilityResponse updateFacility(@PathVariable Long id, @Valid @RequestBody FacilityRequest request) {
        return adminService.updateFacility(id, request);
    }

    @DeleteMapping("/facilities/{id}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void deleteFacility(@PathVariable Long id) {
        adminService.deleteFacility(id);
    }

    // ---------- pitches ----------

    @GetMapping("/pitches")
    public List<PitchResponse> pitches() {
        return adminService.allPitches();
    }

    @PostMapping("/pitches")
    @ResponseStatus(HttpStatus.CREATED)
    public PitchResponse createPitch(@Valid @RequestBody PitchRequest request) {
        return adminService.createPitch(request);
    }

    @PutMapping("/pitches/{id}")
    public PitchResponse updatePitch(@PathVariable Long id, @Valid @RequestBody PitchRequest request) {
        return adminService.updatePitch(id, request);
    }

    @DeleteMapping("/pitches/{id}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void deactivatePitch(@PathVariable Long id) {
        adminService.deactivatePitch(id);
    }

    /** Non-JSON endpoint: multipart/form-data upload, part name "file" (JPEG or PNG, max. 2 MB). */
    @PostMapping(value = "/pitches/{id}/photo", consumes = MediaType.MULTIPART_FORM_DATA_VALUE)
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void uploadPhoto(@PathVariable Long id, @RequestParam("file") MultipartFile file) {
        photoService.upload(id, file);
    }

    // ---------- features ----------

    @PostMapping("/features")
    @ResponseStatus(HttpStatus.CREATED)
    public FeatureResponse createFeature(@Valid @RequestBody FeatureRequest request) {
        return adminService.createFeature(request);
    }

    @DeleteMapping("/features/{id}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void deleteFeature(@PathVariable Long id) {
        adminService.deleteFeature(id);
    }

    // ---------- bookings ----------

    @GetMapping("/bookings")
    public List<BookingResponse> bookings(
            @RequestParam(required = false) Long pitchId,
            @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate from,
            @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate to) {
        return adminService.bookings(pitchId, from, to);
    }

    /**
     * Pagination endpoint: /api/admin/bookings/page?page=0&size=10&sort=startTime,desc
     * page = page number (from 0), size = page size (limit, max. 100), sort = field,direction.
     * Sortable fields: id, startTime, endTime, status.
     */
    @GetMapping("/bookings/page")
    public PageResponse<BookingResponse> bookingsPage(
            @ParameterObject @PageableDefault(size = 10, sort = "startTime", direction = Sort.Direction.DESC)
            Pageable pageable) {
        return adminService.bookingsPage(pageable);
    }

    @DeleteMapping("/bookings/{id}")
    public BookingResponse cancelBooking(@AuthenticationPrincipal UserDetails admin, @PathVariable Long id) {
        return bookingService.cancel(admin.getUsername(), id);
    }

    /** Non-JSON endpoint: CSV report (text/csv) downloaded as a file. */
    @GetMapping(value = "/bookings/export", produces = "text/csv")
    public ResponseEntity<String> exportCsv(
            @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate from,
            @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate to) {
        return ResponseEntity.ok()
                .contentType(new MediaType("text", "csv", StandardCharsets.UTF_8))
                .header(HttpHeaders.CONTENT_DISPOSITION,
                        ContentDisposition.attachment().filename("bookings.csv").build().toString())
                .body(exportService.bookingsCsv(from, to));
    }
}
