package com.fullsquad.controller;

import org.junit.jupiter.api.Test;

import java.time.LocalDate;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.http.MediaType;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.web.servlet.MockMvc;

import static org.hamcrest.Matchers.containsString;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.httpBasic;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

/** Starts the whole application (Flyway migrations, security) on the in-memory H2 database. */
@SpringBootTest
@ActiveProfiles("h2")
@AutoConfigureMockMvc
class ApiIntegrationTest {

    @Autowired
    MockMvc mvc;

    @Test
    void pitchesArePublic() throws Exception {
        mvc.perform(get("/api/pitches"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.length()").value(3));
    }

    @Test
    void bookingsRequireLogin() throws Exception {
        mvc.perform(get("/api/bookings/me"))
                .andExpect(status().isUnauthorized());
    }

    @Test
    void playerCannotUseAdminEndpoints() throws Exception {
        mvc.perform(get("/api/admin/bookings").with(httpBasic("alp@fullsquad.hu", "password")))
                .andExpect(status().isForbidden());
    }

    @Test
    void registerNewUser() throws Exception {
        mvc.perform(post("/api/auth/register")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"fullName":"New Player","email":"new@fullsquad.hu","password":"secret123"}
                                """))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.role").value("PLAYER"));
    }

    @Test
    void adminCanExportCsv() throws Exception {
        mvc.perform(get("/api/admin/bookings/export").with(httpBasic("admin@fullsquad.hu", "password")))
                .andExpect(status().isOk())
                .andExpect(content().contentTypeCompatibleWith("text/csv"))
                .andExpect(content().string(containsString("id,facility,pitch")));
    }

    @Test
    void openMatchesContainDemoData() throws Exception {
        mvc.perform(get("/api/matches/open").with(httpBasic("alp@fullsquad.hu", "password")))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.length()").value(2));
    }

    @Test
    void adminCanPageAndSortBookings() throws Exception {
        mvc.perform(get("/api/admin/bookings/page?page=0&size=2&sort=startTime,asc")
                        .with(httpBasic("admin@fullsquad.hu", "password")))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.content.length()").value(2))
                .andExpect(jsonPath("$.size").value(2))
                .andExpect(jsonPath("$.totalElements").value(3))
                .andExpect(jsonPath("$.totalPages").value(2));
    }

    @Test
    void sortingByUnknownFieldIsBadRequest() throws Exception {
        mvc.perform(get("/api/admin/bookings/page?sort=nonsense").with(httpBasic("admin@fullsquad.hu", "password")))
                .andExpect(status().isBadRequest());
    }

    @Test
    void pitchScheduleShowsBookedSlots() throws Exception {
        // DemoDataLoader books pitch 1 the day after tomorrow at 18:00
        mvc.perform(get("/api/pitches/1/booked-slots?date=" + LocalDate.now().plusDays(2)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.length()").value(1));
    }
}
