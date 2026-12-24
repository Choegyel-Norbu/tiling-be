package com.tilingroofing.api.controller;

import com.tilingroofing.config.JwtTokenProvider;
import com.tilingroofing.domain.entity.Booking;
import com.tilingroofing.domain.entity.Rating;
import com.tilingroofing.domain.entity.User;
import com.tilingroofing.domain.enums.BookingStatus;
import com.tilingroofing.domain.enums.JobSize;
import com.tilingroofing.domain.enums.TimeSlot;
import com.tilingroofing.domain.repository.BookingRepository;
import com.tilingroofing.domain.repository.RatingRepository;
import com.tilingroofing.domain.repository.RoleRepository;
import com.tilingroofing.domain.repository.UserRepository;
import com.tilingroofing.service.UploadThingScriptService;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.test.mock.mockito.MockBean;
import org.springframework.http.MediaType;
import org.springframework.test.context.DynamicPropertyRegistry;
import org.springframework.test.context.DynamicPropertySource;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.request.MockHttpServletRequestBuilder;
import org.springframework.transaction.annotation.Transactional;
import org.testcontainers.containers.MySQLContainer;
import org.testcontainers.junit.jupiter.Container;
import org.testcontainers.junit.jupiter.Testcontainers;

import jakarta.persistence.EntityManager;
import java.time.LocalDate;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@SpringBootTest
@AutoConfigureMockMvc
@Testcontainers
@Transactional
class RatingControllerIntegrationTest {

    @Container
    static final MySQLContainer<?> MYSQL = new MySQLContainer<>("mysql:8.0");

    @DynamicPropertySource
    static void properties(DynamicPropertyRegistry registry) {
        registry.add("spring.datasource.url", MYSQL::getJdbcUrl);
        registry.add("spring.datasource.username", MYSQL::getUsername);
        registry.add("spring.datasource.password", MYSQL::getPassword);
        registry.add("app.google.client-id", () -> "test-client-id");
    }

    @Autowired private MockMvc mockMvc;
    @Autowired private JwtTokenProvider jwtTokenProvider;
    @Autowired private UserRepository userRepository;
    @Autowired private RoleRepository roleRepository;
    @Autowired private BookingRepository bookingRepository;
    @Autowired private RatingRepository ratingRepository;
    @Autowired private EntityManager entityManager;

    @MockBean private UploadThingScriptService uploadThingScriptService;

    private String ownerToken;
    private String otherToken;
    private Booking booking;

    @BeforeEach
    void setUp() {
        User owner = saveUser("owner@test.local");
        ownerToken = tokenFor(owner);
        otherToken = tokenFor(saveUser("other@test.local"));
        booking = bookingRepository.save(Booking.builder()
                .bookingRef("TR-RATE-1")
                .serviceId("waterproofing")
                .status(BookingStatus.COMPLETED)
                .jobSize(JobSize.values()[0])
                .timeSlot(TimeSlot.values()[0])
                .preferredDate(LocalDate.now().plusDays(5))
                .suburb("Perth")
                .postcode("6000")
                .customerPhone("0412345678")
                .user(owner)
                .build());
    }

    private User saveUser(String email) {
        return userRepository.save(User.builder()
                .email(email)
                .name(email)
                .role(roleRepository.findByName("USER").orElseThrow())
                .build());
    }

    private String tokenFor(User user) {
        return jwtTokenProvider.generateToken(String.valueOf(user.getId()), user.getEmail(), user.getName());
    }

    private MockHttpServletRequestBuilder as(String token, MockHttpServletRequestBuilder request) {
        return request.header("Authorization", "Bearer " + token);
    }

    private long rate(String token, String body) throws Exception {
        String response = mockMvc.perform(as(token, post("/api/ratings/bookings/" + booking.getId()))
                        .contentType(MediaType.APPLICATION_JSON).content(body))
                .andExpect(status().isCreated())
                .andReturn().getResponse().getContentAsString();
        entityManager.flush();
        entityManager.clear();
        return Long.parseLong(response.replaceAll(".*?\"id\":(\\d+).*", "$1"));
    }

    private Rating savedRating() {
        return ratingRepository.findByBookingId(booking.getId()).orElseThrow();
    }

    @Test
    void ownerSeesTheirRatingOnTheBookingAfterRatingIt() throws Exception {
        long ratingId = rate(ownerToken, "{\"rating\":8,\"comment\":\"Neat job\"}");

        mockMvc.perform(as(ownerToken, get("/api/bookings/my-bookings")))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.content[0].ratingId").value(ratingId))
                .andExpect(jsonPath("$.data.content[0].rating").value(8))
                .andExpect(jsonPath("$.data.content[0].ratingComment").value("Neat job"));
    }

    @Test
    void adminSeesTheCustomersRatingInTheBookingList() throws Exception {
        long ratingId = rate(ownerToken, "{\"rating\":9,\"comment\":\"Tidy and on time\"}");
        User admin = userRepository.save(User.builder()
                .email("admin@test.local")
                .name("Admin")
                .role(roleRepository.findByName("ADMIN").orElseThrow())
                .build());

        mockMvc.perform(as(tokenFor(admin), get("/api/bookings")))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.content[?(@.bookingRef == 'TR-RATE-1')].ratingId").value(org.hamcrest.Matchers.contains((int) ratingId)))
                .andExpect(jsonPath("$.data.content[?(@.bookingRef == 'TR-RATE-1')].rating").value(org.hamcrest.Matchers.contains(9)))
                .andExpect(jsonPath("$.data.content[?(@.bookingRef == 'TR-RATE-1')].ratingComment").value(org.hamcrest.Matchers.contains("Tidy and on time")));
    }

    @Test
    void unratedBookingHasNoRatingFields() throws Exception {
        mockMvc.perform(as(ownerToken, get("/api/bookings/my-bookings")))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.content[0].ratingId").doesNotExist())
                .andExpect(jsonPath("$.data.content[0].rating").doesNotExist());
    }

    @Test
    void secondRatingForSameBookingIsRejectedAndFirstIsKept() throws Exception {
        rate(ownerToken, "{\"rating\":8,\"comment\":\"Neat job\"}");

        mockMvc.perform(as(ownerToken, post("/api/ratings/bookings/" + booking.getId()))
                        .contentType(MediaType.APPLICATION_JSON).content("{\"rating\":2}"))
                .andExpect(status().is4xxClientError());

        assertThat(ratingRepository.count()).isEqualTo(1);
        assertThat(savedRating().getRating()).isEqualTo(8);
    }

    @Test
    void ownerEditsTheirExistingRating() throws Exception {
        long ratingId = rate(ownerToken, "{\"rating\":8,\"comment\":\"Neat job\"}");

        mockMvc.perform(as(ownerToken, put("/api/ratings/" + ratingId))
                        .contentType(MediaType.APPLICATION_JSON).content("{\"rating\":10,\"comment\":\"Even better than I thought\"}"))
                .andExpect(status().isOk());

        mockMvc.perform(as(ownerToken, get("/api/bookings/my-bookings")))
                .andExpect(jsonPath("$.data.content[0].ratingId").value(ratingId))
                .andExpect(jsonPath("$.data.content[0].rating").value(10))
                .andExpect(jsonPath("$.data.content[0].ratingComment").value("Even better than I thought"));
        assertThat(ratingRepository.count()).isEqualTo(1);
    }

    @Test
    void ownerCanClearTheCommentWhenEditing() throws Exception {
        long ratingId = rate(ownerToken, "{\"rating\":8,\"comment\":\"Neat job\"}");

        mockMvc.perform(as(ownerToken, put("/api/ratings/" + ratingId))
                        .contentType(MediaType.APPLICATION_JSON).content("{\"rating\":7,\"comment\":\"\"}"))
                .andExpect(status().isOk());

        mockMvc.perform(as(ownerToken, get("/api/bookings/my-bookings")))
                .andExpect(jsonPath("$.data.content[0].rating").value(7))
                .andExpect(jsonPath("$.data.content[0].ratingComment").doesNotExist());
    }

    @Test
    void editWithOutOfRangeRatingIsRejectedAndNothingChanges() throws Exception {
        long ratingId = rate(ownerToken, "{\"rating\":8}");

        mockMvc.perform(as(ownerToken, put("/api/ratings/" + ratingId))
                        .contentType(MediaType.APPLICATION_JSON).content("{\"rating\":11}"))
                .andExpect(status().isBadRequest());

        assertThat(savedRating().getRating()).isEqualTo(8);
    }

    @Test
    void anotherCustomerCannotRateSomeoneElsesBooking() throws Exception {
        mockMvc.perform(as(otherToken, post("/api/ratings/bookings/" + booking.getId()))
                        .contentType(MediaType.APPLICATION_JSON).content("{\"rating\":1}"))
                .andExpect(status().isNotFound());

        assertThat(ratingRepository.count()).isZero();
    }

    @Test
    void anotherCustomerCannotEditSomeoneElsesRating() throws Exception {
        long ratingId = rate(ownerToken, "{\"rating\":8,\"comment\":\"Neat job\"}");

        mockMvc.perform(as(otherToken, put("/api/ratings/" + ratingId))
                        .contentType(MediaType.APPLICATION_JSON).content("{\"rating\":1,\"comment\":\"Hacked\"}"))
                .andExpect(status().isNotFound());

        assertThat(savedRating().getRating()).isEqualTo(8);
        assertThat(savedRating().getComment()).isEqualTo("Neat job");
    }

    @Test
    void anonymousVisitorCannotRateOrEdit() throws Exception {
        long ratingId = rate(ownerToken, "{\"rating\":8}");

        mockMvc.perform(post("/api/ratings/bookings/" + booking.getId())
                        .contentType(MediaType.APPLICATION_JSON).content("{\"rating\":1}"))
                .andExpect(status().isForbidden());
        mockMvc.perform(put("/api/ratings/" + ratingId)
                        .contentType(MediaType.APPLICATION_JSON).content("{\"rating\":1}"))
                .andExpect(status().isForbidden());

        assertThat(savedRating().getRating()).isEqualTo(8);
    }
}
