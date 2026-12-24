package com.tilingroofing.api.controller;

import com.tilingroofing.api.dto.response.UploadThingUploadResponse;
import com.tilingroofing.config.JwtTokenProvider;
import com.tilingroofing.domain.entity.Booking;
import com.tilingroofing.domain.entity.GalleryItem;
import com.tilingroofing.domain.entity.Testimonial;
import com.tilingroofing.domain.entity.User;
import com.tilingroofing.domain.enums.JobSize;
import com.tilingroofing.domain.enums.TimeSlot;
import com.tilingroofing.domain.repository.BookingRepository;
import com.tilingroofing.domain.repository.GalleryCategoryRepository;
import com.tilingroofing.domain.repository.GalleryItemRepository;
import com.tilingroofing.domain.repository.ServiceOfferingRepository;
import com.tilingroofing.domain.repository.RoleRepository;
import com.tilingroofing.domain.repository.SiteSettingRepository;
import com.tilingroofing.domain.repository.TeamMemberRepository;
import com.tilingroofing.domain.repository.TestimonialRepository;
import com.tilingroofing.domain.repository.UserRepository;
import com.tilingroofing.service.UploadThingScriptService;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.test.mock.mockito.MockBean;
import org.springframework.http.MediaType;
import org.springframework.mock.web.MockMultipartFile;
import org.springframework.test.context.DynamicPropertyRegistry;
import org.springframework.test.context.DynamicPropertySource;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.request.MockHttpServletRequestBuilder;
import org.springframework.transaction.annotation.Transactional;
import org.testcontainers.containers.MySQLContainer;
import org.testcontainers.junit.jupiter.Container;
import org.testcontainers.junit.jupiter.Testcontainers;

import java.time.LocalDate;

import static org.assertj.core.api.Assertions.assertThat;
import static org.hamcrest.Matchers.hasItem;
import static org.hamcrest.Matchers.not;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@SpringBootTest
@AutoConfigureMockMvc
@Testcontainers
@Transactional
class ContentControllerIntegrationTest {

    @Container
    static final MySQLContainer<?> MYSQL = new MySQLContainer<>("mysql:8.0");

    @DynamicPropertySource
    static void properties(DynamicPropertyRegistry registry) {
        registry.add("spring.datasource.url", MYSQL::getJdbcUrl);
        registry.add("spring.datasource.username", MYSQL::getUsername);
        registry.add("spring.datasource.password", MYSQL::getPassword);
        registry.add("app.google.client-id", () -> "test-client-id");
    }

    private static final String VALID_GALLERY = """
            {"title":"New bathroom","category":"Bathroom","description":"Fresh tiles",
             "imageUrl":"https://utfs.io/f/abc","videoUrl":"","videoLength":"",
             "width":1200,"height":900,"displayOrder":0,"published":true}
            """;

    @Autowired private MockMvc mockMvc;
    @Autowired private JwtTokenProvider jwtTokenProvider;
    @Autowired private UserRepository userRepository;
    @Autowired private RoleRepository roleRepository;
    @Autowired private GalleryItemRepository galleryItemRepository;
    @Autowired private TeamMemberRepository teamMemberRepository;
    @Autowired private TestimonialRepository testimonialRepository;
    @Autowired private SiteSettingRepository siteSettingRepository;
    @Autowired private ServiceOfferingRepository serviceRepository;
    @Autowired private GalleryCategoryRepository categoryRepository;
    @Autowired private BookingRepository bookingRepository;

    @MockBean private UploadThingScriptService uploadThingScriptService;

    private String adminToken;
    private String userToken;

    @BeforeEach
    void createUsers() {
        adminToken = tokenFor(saveUser("admin@test.local", "ADMIN"));
        userToken = tokenFor(saveUser("customer@test.local", "USER"));
    }

    private static final String VALID_SERVICE = """
            {"title":"Bathroom Renovation & Repairs","summary":"Full refits","description":"Strip out and rebuild.",
             "icon":"Bath","imageUrl":"https://utfs.io/f/bath","timeframe":"5-10 days",
             "idealFor":["Ensuites"," Main bathrooms ","Ensuites"],"materials":["Porcelain"],
             "displayOrder":6,"published":true}
            """;

    private long idFrom(String body) {
        return Long.parseLong(body.replaceAll(".*?\"id\":(\\d+).*", "$1"));
    }

    private User saveUser(String email, String role) {
        return userRepository.save(User.builder()
                .email(email)
                .name(email)
                .role(roleRepository.findByName(role).orElseThrow())
                .build());
    }

    private String tokenFor(User user) {
        return jwtTokenProvider.generateToken(String.valueOf(user.getId()), user.getEmail(), user.getName());
    }

    private MockHttpServletRequestBuilder as(String token, MockHttpServletRequestBuilder request) {
        return request.header("Authorization", "Bearer " + token);
    }

    @Nested
    class PublicContent {

        @Test
        void visitorSeesOnlyPublishedGalleryItemsInDisplayOrder() throws Exception {
            galleryItemRepository.save(GalleryItem.builder()
                    .title("Hidden draft").category("Bathroom").imageUrl("/draft.jpeg")
                    .width(10).height(10).displayOrder(0).published(false).build());

            mockMvc.perform(get("/api/content/gallery"))
                    .andExpect(status().isOk())
                    .andExpect(jsonPath("$.data.length()").value(19))
                    .andExpect(jsonPath("$.data[0].displayOrder").value(1))
                    .andExpect(jsonPath("$.data[*].title", not(hasItem("Hidden draft"))));
        }

        @Test
        void visitorDoesNotSeeUnpublishedTestimonials() throws Exception {
            testimonialRepository.save(Testimonial.builder()
                    .authorName("Secret Sam").quote("Not ready").rating(5).displayOrder(0).published(false).build());

            mockMvc.perform(get("/api/content/testimonials"))
                    .andExpect(status().isOk())
                    .andExpect(jsonPath("$.data[*].authorName", not(hasItem("Secret Sam"))));

            mockMvc.perform(as(adminToken, get("/api/admin/content/testimonials")))
                    .andExpect(status().isOk())
                    .andExpect(jsonPath("$.data[*].authorName", hasItem("Secret Sam")));
        }

        @Test
        void visitorCanReadSeededTeamAndSettings() throws Exception {
            mockMvc.perform(get("/api/content/team"))
                    .andExpect(status().isOk())
                    .andExpect(jsonPath("$.data.length()").value(3))
                    .andExpect(jsonPath("$.data[0].name").value("Rinchen Dorji"));

            mockMvc.perform(get("/api/content/settings"))
                    .andExpect(status().isOk())
                    .andExpect(jsonPath("$.data.phone").value("0451 270 951"));
        }

        @Test
        void visitorCannotWriteThroughPublicPaths() throws Exception {
            long before = galleryItemRepository.count();

            mockMvc.perform(post("/api/content/gallery").contentType(MediaType.APPLICATION_JSON).content(VALID_GALLERY))
                    .andExpect(status().is4xxClientError());

            assertThat(galleryItemRepository.count()).isEqualTo(before);
        }
    }

    @Nested
    class ClientReviewSubmission {

        @Test
        void anonymousVisitorMustSignInToSubmitAndNothingIsSaved() throws Exception {
            long before = testimonialRepository.count();

            mockMvc.perform(post("/api/content/reviews").contentType(MediaType.APPLICATION_JSON)
                            .content("{\"authorName\":\"Ann\",\"quote\":\"Great\",\"rating\":5}"))
                    .andExpect(status().isForbidden());

            assertThat(testimonialRepository.count()).isEqualTo(before);
        }

        @Test
        void signedInClientSubmitsReviewThatStaysHiddenUntilAdminPublishesIt() throws Exception {
            User client = saveUser("karma@test.local", "USER");
            client.setPicture("https://lh3.googleusercontent.com/a/karma-photo");
            String clientToken = tokenFor(userRepository.save(client));

            mockMvc.perform(as(clientToken, post("/api/content/reviews")).contentType(MediaType.APPLICATION_JSON)
                            .content("{\"authorName\":\"  Karma W. \",\"location\":\"\",\"quote\":\" Lovely bathroom \",\"rating\":4}"))
                    .andExpect(status().isCreated())
                    .andExpect(jsonPath("$.data").doesNotExist());

            Testimonial saved = testimonialRepository.findAll().stream()
                    .filter(t -> "Karma W.".equals(t.getAuthorName())).findFirst().orElseThrow();
            assertThat(saved.getPublished()).isFalse();
            assertThat(saved.getQuote()).isEqualTo("Lovely bathroom");
            assertThat(saved.getLocation()).isNull();
            assertThat(saved.getRating()).isEqualTo(4);
            assertThat(saved.getDisplayOrder()).isEqualTo(21);
            assertThat(saved.getPhotoUrl()).isEqualTo("https://lh3.googleusercontent.com/a/karma-photo");

            mockMvc.perform(get("/api/content/testimonials"))
                    .andExpect(jsonPath("$.data[*].authorName", not(hasItem("Karma W."))));
            mockMvc.perform(as(adminToken, get("/api/admin/content/testimonials")))
                    .andExpect(jsonPath("$.data[*].authorName", hasItem("Karma W.")))
                    .andExpect(jsonPath("$.data[*].photoUrl", hasItem("https://lh3.googleusercontent.com/a/karma-photo")));
        }

        @Test
        void clientCannotPublishOwnReviewOrSetItsPosition() throws Exception {
            mockMvc.perform(as(userToken, post("/api/content/reviews")).contentType(MediaType.APPLICATION_JSON)
                            .content("{\"authorName\":\"Pushy Pete\",\"quote\":\"Great\",\"rating\":5,\"published\":true,\"displayOrder\":0,\"photoUrl\":\"https://evil.example/x.png\"}"))
                    .andExpect(status().isCreated());

            Testimonial saved = testimonialRepository.findAll().stream()
                    .filter(t -> "Pushy Pete".equals(t.getAuthorName())).findFirst().orElseThrow();
            assertThat(saved.getPublished()).isFalse();
            assertThat(saved.getDisplayOrder()).isNotZero();
            assertThat(saved.getPhotoUrl()).isNull();
        }

        @Test
        void invalidReviewIsRejectedAndNothingIsSaved() throws Exception {
            long before = testimonialRepository.count();

            mockMvc.perform(as(userToken, post("/api/content/reviews")).contentType(MediaType.APPLICATION_JSON)
                            .content("{\"authorName\":\"Ann\",\"quote\":\"Great\",\"rating\":0}"))
                    .andExpect(status().isBadRequest());
            mockMvc.perform(as(userToken, post("/api/content/reviews")).contentType(MediaType.APPLICATION_JSON)
                            .content("{\"authorName\":\"Ann\",\"quote\":\"Great\",\"rating\":6}"))
                    .andExpect(status().isBadRequest());
            mockMvc.perform(as(userToken, post("/api/content/reviews")).contentType(MediaType.APPLICATION_JSON)
                            .content("{\"authorName\":\"  \",\"quote\":\"Great\",\"rating\":5}"))
                    .andExpect(status().isBadRequest());
            mockMvc.perform(as(userToken, post("/api/content/reviews")).contentType(MediaType.APPLICATION_JSON)
                            .content("{\"authorName\":\"Ann\",\"quote\":\"" + "x".repeat(1001) + "\",\"rating\":5}"))
                    .andExpect(status().isBadRequest());

            assertThat(testimonialRepository.count()).isEqualTo(before);
        }

        private static final String REVIEW = "{\"authorName\":\"Tashi\",\"location\":\"Perth\",\"quote\":\"Solid work\",\"rating\":4}";

        private Testimonial reviewOf(String authorName) {
            return testimonialRepository.findAll().stream()
                    .filter(t -> authorName.equals(t.getAuthorName())).findFirst().orElseThrow();
        }

        @Test
        void secondReviewFromSameAccountIsRejectedAndFirstIsKept() throws Exception {
            mockMvc.perform(as(userToken, post("/api/content/reviews")).contentType(MediaType.APPLICATION_JSON).content(REVIEW))
                    .andExpect(status().isCreated());
            long after = testimonialRepository.count();

            mockMvc.perform(as(userToken, post("/api/content/reviews")).contentType(MediaType.APPLICATION_JSON)
                            .content("{\"authorName\":\"Tashi again\",\"quote\":\"Second\",\"rating\":1}"))
                    .andExpect(status().isConflict());

            assertThat(testimonialRepository.count()).isEqualTo(after);
            assertThat(reviewOf("Tashi").getQuote()).isEqualTo("Solid work");
        }

        @Test
        void clientLoadsTheirOwnReview() throws Exception {
            mockMvc.perform(as(userToken, get("/api/content/reviews/mine")))
                    .andExpect(status().isOk())
                    .andExpect(jsonPath("$.data").doesNotExist());

            mockMvc.perform(as(userToken, post("/api/content/reviews")).contentType(MediaType.APPLICATION_JSON).content(REVIEW))
                    .andExpect(status().isCreated());

            mockMvc.perform(as(userToken, get("/api/content/reviews/mine")))
                    .andExpect(status().isOk())
                    .andExpect(jsonPath("$.data.authorName").value("Tashi"))
                    .andExpect(jsonPath("$.data.location").value("Perth"))
                    .andExpect(jsonPath("$.data.quote").value("Solid work"))
                    .andExpect(jsonPath("$.data.rating").value(4))
                    .andExpect(jsonPath("$.data.published").value(false));
        }

        @Test
        void clientDoesNotSeeSomeoneElsesReviewAsTheirs() throws Exception {
            mockMvc.perform(as(userToken, post("/api/content/reviews")).contentType(MediaType.APPLICATION_JSON).content(REVIEW))
                    .andExpect(status().isCreated());
            String otherToken = tokenFor(saveUser("other@test.local", "USER"));

            mockMvc.perform(as(otherToken, get("/api/content/reviews/mine")))
                    .andExpect(status().isOk())
                    .andExpect(jsonPath("$.data").doesNotExist());
            mockMvc.perform(as(otherToken, put("/api/content/reviews/mine")).contentType(MediaType.APPLICATION_JSON)
                            .content("{\"authorName\":\"Hijack\",\"quote\":\"Bad\",\"rating\":1}"))
                    .andExpect(status().isNotFound());

            assertThat(reviewOf("Tashi").getQuote()).isEqualTo("Solid work");
        }

        @Test
        void clientEditsTheirReviewAndItGoesBackForApproval() throws Exception {
            mockMvc.perform(as(userToken, post("/api/content/reviews")).contentType(MediaType.APPLICATION_JSON).content(REVIEW))
                    .andExpect(status().isCreated());
            Testimonial review = reviewOf("Tashi");
            review.setPublished(true);
            testimonialRepository.save(review);
            long count = testimonialRepository.count();

            mockMvc.perform(as(userToken, put("/api/content/reviews/mine")).contentType(MediaType.APPLICATION_JSON)
                            .content("{\"authorName\":\"Tashi D.\",\"location\":\"\",\"quote\":\" Even better now \",\"rating\":5,\"published\":true}"))
                    .andExpect(status().isOk())
                    .andExpect(jsonPath("$.data.quote").value("Even better now"))
                    .andExpect(jsonPath("$.data.published").value(false));

            Testimonial edited = testimonialRepository.findById(review.getId()).orElseThrow();
            assertThat(edited.getAuthorName()).isEqualTo("Tashi D.");
            assertThat(edited.getLocation()).isNull();
            assertThat(edited.getRating()).isEqualTo(5);
            assertThat(edited.getPublished()).isFalse();
            assertThat(testimonialRepository.count()).isEqualTo(count);
            mockMvc.perform(get("/api/content/testimonials"))
                    .andExpect(jsonPath("$.data[*].authorName", not(hasItem("Tashi D."))));
        }

        @Test
        void invalidEditIsRejectedAndReviewIsUnchanged() throws Exception {
            mockMvc.perform(as(userToken, post("/api/content/reviews")).contentType(MediaType.APPLICATION_JSON).content(REVIEW))
                    .andExpect(status().isCreated());

            mockMvc.perform(as(userToken, put("/api/content/reviews/mine")).contentType(MediaType.APPLICATION_JSON)
                            .content("{\"authorName\":\"Tashi\",\"quote\":\"Solid work\",\"rating\":9}"))
                    .andExpect(status().isBadRequest());

            assertThat(reviewOf("Tashi").getRating()).isEqualTo(4);
        }

        @Test
        void editingWithoutAReviewIsNotFoundAndNothingIsCreated() throws Exception {
            long before = testimonialRepository.count();

            mockMvc.perform(as(userToken, put("/api/content/reviews/mine")).contentType(MediaType.APPLICATION_JSON).content(REVIEW))
                    .andExpect(status().isNotFound());

            assertThat(testimonialRepository.count()).isEqualTo(before);
        }

        @Test
        void anonymousVisitorCannotLoadOrEditAReview() throws Exception {
            mockMvc.perform(get("/api/content/reviews/mine"))
                    .andExpect(status().isForbidden());
            mockMvc.perform(put("/api/content/reviews/mine").contentType(MediaType.APPLICATION_JSON).content(REVIEW))
                    .andExpect(status().isForbidden());
        }

        @Test
        void publicReviewLinkDoesNotOpenOtherContentWrites() throws Exception {
            long before = testimonialRepository.count();

            mockMvc.perform(post("/api/content/testimonials").contentType(MediaType.APPLICATION_JSON)
                            .content("{\"authorName\":\"Ann\",\"quote\":\"Great\",\"rating\":5,\"displayOrder\":0,\"published\":true}"))
                    .andExpect(status().is4xxClientError());
            mockMvc.perform(put("/api/content/reviews").contentType(MediaType.APPLICATION_JSON)
                            .content("{\"authorName\":\"Ann\",\"quote\":\"Great\",\"rating\":5}"))
                    .andExpect(status().is4xxClientError());

            assertThat(testimonialRepository.count()).isEqualTo(before);
        }
    }

    @Nested
    class AdminAccess {

        @Test
        void anonymousRequestIsRejectedAndNothingIsCreated() throws Exception {
            long before = galleryItemRepository.count();

            mockMvc.perform(post("/api/admin/content/gallery").contentType(MediaType.APPLICATION_JSON).content(VALID_GALLERY))
                    .andExpect(status().isForbidden());

            assertThat(galleryItemRepository.count()).isEqualTo(before);
        }

        @Test
        void customerIsForbiddenFromAdminEndpointsAndNothingIsCreated() throws Exception {
            long before = galleryItemRepository.count();

            mockMvc.perform(as(userToken, post("/api/admin/content/gallery"))
                            .contentType(MediaType.APPLICATION_JSON).content(VALID_GALLERY))
                    .andExpect(status().isForbidden());
            mockMvc.perform(as(userToken, get("/api/admin/content/gallery")))
                    .andExpect(status().isForbidden());
            mockMvc.perform(as(userToken, put("/api/admin/content/settings"))
                            .contentType(MediaType.APPLICATION_JSON).content("{\"phone\":\"0400 000 000\"}"))
                    .andExpect(status().isForbidden());

            assertThat(galleryItemRepository.count()).isEqualTo(before);
            assertThat(siteSettingRepository.findById("phone").orElseThrow().getValue()).isEqualTo("0451 270 951");
        }
    }

    @Nested
    class GalleryManagement {

        @Test
        void adminCreatesUpdatesAndDeletesGalleryItem() throws Exception {
            String body = mockMvc.perform(as(adminToken, post("/api/admin/content/gallery"))
                            .contentType(MediaType.APPLICATION_JSON).content(VALID_GALLERY))
                    .andExpect(status().isCreated())
                    .andExpect(jsonPath("$.data.title").value("New bathroom"))
                    .andExpect(jsonPath("$.data.videoUrl").doesNotExist())
                    .andReturn().getResponse().getContentAsString();
            long id = Long.parseLong(body.replaceAll(".*\"id\":(\\d+).*", "$1"));

            mockMvc.perform(as(adminToken, put("/api/admin/content/gallery/" + id))
                            .contentType(MediaType.APPLICATION_JSON)
                            .content(VALID_GALLERY.replace("New bathroom", "Renamed").replace("\"published\":true", "\"published\":false")))
                    .andExpect(status().isOk())
                    .andExpect(jsonPath("$.data.title").value("Renamed"));
            GalleryItem saved = galleryItemRepository.findById(id).orElseThrow();
            assertThat(saved.getTitle()).isEqualTo("Renamed");
            assertThat(saved.getPublished()).isFalse();

            mockMvc.perform(as(adminToken, delete("/api/admin/content/gallery/" + id)))
                    .andExpect(status().isNoContent());
            assertThat(galleryItemRepository.existsById(id)).isFalse();

            mockMvc.perform(as(adminToken, delete("/api/admin/content/gallery/" + id)))
                    .andExpect(status().isNotFound());
        }

        @Test
        void updatingMissingItemReturnsNotFound() throws Exception {
            mockMvc.perform(as(adminToken, put("/api/admin/content/gallery/999999"))
                            .contentType(MediaType.APPLICATION_JSON).content(VALID_GALLERY))
                    .andExpect(status().isNotFound());
        }

        @Test
        void scriptLinksAndMissingFieldsAreRejectedAndNothingIsCreated() throws Exception {
            long before = galleryItemRepository.count();

            mockMvc.perform(as(adminToken, post("/api/admin/content/gallery"))
                            .contentType(MediaType.APPLICATION_JSON)
                            .content(VALID_GALLERY.replace("https://utfs.io/f/abc", "javascript:alert(1)")))
                    .andExpect(status().isBadRequest());
            mockMvc.perform(as(adminToken, post("/api/admin/content/gallery"))
                            .contentType(MediaType.APPLICATION_JSON)
                            .content(VALID_GALLERY.replace("\"title\":\"New bathroom\"", "\"title\":\"\"")))
                    .andExpect(status().isBadRequest());
            mockMvc.perform(as(adminToken, post("/api/admin/content/gallery"))
                            .contentType(MediaType.APPLICATION_JSON)
                            .content(VALID_GALLERY.replace("\"width\":1200", "\"width\":0")))
                    .andExpect(status().isBadRequest());

            assertThat(galleryItemRepository.count()).isEqualTo(before);
        }
    }

    @Nested
    class TeamAndTestimonialManagement {

        @Test
        void adminManagesTeamMembers() throws Exception {
            String body = mockMvc.perform(as(adminToken, post("/api/admin/content/team"))
                            .contentType(MediaType.APPLICATION_JSON)
                            .content("{\"name\":\"Pema\",\"role\":\"Apprentice\",\"bio\":\"\",\"photoUrl\":\"/pema.jpeg\",\"displayOrder\":4,\"published\":true}"))
                    .andExpect(status().isCreated())
                    .andExpect(jsonPath("$.data.bio").doesNotExist())
                    .andReturn().getResponse().getContentAsString();
            long id = Long.parseLong(body.replaceAll(".*\"id\":(\\d+).*", "$1"));

            mockMvc.perform(get("/api/content/team"))
                    .andExpect(jsonPath("$.data[*].name", hasItem("Pema")));

            mockMvc.perform(as(adminToken, delete("/api/admin/content/team/" + id)))
                    .andExpect(status().isNoContent());
            assertThat(teamMemberRepository.existsById(id)).isFalse();
        }

        @Test
        void testimonialRatingMustBeOneToFive() throws Exception {
            long before = testimonialRepository.count();

            mockMvc.perform(as(adminToken, post("/api/admin/content/testimonials"))
                            .contentType(MediaType.APPLICATION_JSON)
                            .content("{\"authorName\":\"Ann\",\"quote\":\"Great\",\"rating\":6,\"displayOrder\":0,\"published\":true}"))
                    .andExpect(status().isBadRequest());

            assertThat(testimonialRepository.count()).isEqualTo(before);
        }

        private Testimonial clientReview() {
            return testimonialRepository.save(Testimonial.builder()
                    .authorName("Client Kim").location("Perth").quote("Original words").rating(4)
                    .displayOrder(30).published(false).build());
        }

        @Test
        void adminPublishesAndHidesAReviewWithoutChangingItsWords() throws Exception {
            Testimonial review = clientReview();

            mockMvc.perform(as(adminToken, patch("/api/admin/content/testimonials/" + review.getId() + "/published"))
                            .contentType(MediaType.APPLICATION_JSON).content("{\"published\":true}"))
                    .andExpect(status().isOk())
                    .andExpect(jsonPath("$.data.published").value(true))
                    .andExpect(jsonPath("$.data.quote").value("Original words"));
            mockMvc.perform(get("/api/content/testimonials"))
                    .andExpect(jsonPath("$.data[*].authorName", hasItem("Client Kim")));

            mockMvc.perform(as(adminToken, patch("/api/admin/content/testimonials/" + review.getId() + "/published"))
                            .contentType(MediaType.APPLICATION_JSON).content("{\"published\":false}"))
                    .andExpect(status().isOk());
            mockMvc.perform(get("/api/content/testimonials"))
                    .andExpect(jsonPath("$.data[*].authorName", not(hasItem("Client Kim"))));

            Testimonial saved = testimonialRepository.findById(review.getId()).orElseThrow();
            assertThat(saved.getQuote()).isEqualTo("Original words");
            assertThat(saved.getRating()).isEqualTo(4);
        }

        @Test
        void adminCannotEditTheWordsOfAReview() throws Exception {
            Testimonial review = clientReview();

            mockMvc.perform(as(adminToken, put("/api/admin/content/testimonials/" + review.getId()))
                            .contentType(MediaType.APPLICATION_JSON)
                            .content("{\"authorName\":\"Client Kim\",\"quote\":\"Rewritten by admin\",\"rating\":5,\"displayOrder\":30,\"published\":true}"))
                    .andExpect(status().isMethodNotAllowed());

            Testimonial saved = testimonialRepository.findById(review.getId()).orElseThrow();
            assertThat(saved.getQuote()).isEqualTo("Original words");
            assertThat(saved.getRating()).isEqualTo(4);
            assertThat(saved.getPublished()).isFalse();
        }

        @Test
        void customerCannotPublishAReview() throws Exception {
            Testimonial review = clientReview();

            mockMvc.perform(as(userToken, patch("/api/admin/content/testimonials/" + review.getId() + "/published"))
                            .contentType(MediaType.APPLICATION_JSON).content("{\"published\":true}"))
                    .andExpect(status().isForbidden());

            assertThat(testimonialRepository.findById(review.getId()).orElseThrow().getPublished()).isFalse();
        }

        @Test
        void publishWithoutAValueOrForUnknownReviewIsRejected() throws Exception {
            Testimonial review = clientReview();

            mockMvc.perform(as(adminToken, patch("/api/admin/content/testimonials/" + review.getId() + "/published"))
                            .contentType(MediaType.APPLICATION_JSON).content("{}"))
                    .andExpect(status().isBadRequest());
            mockMvc.perform(as(adminToken, patch("/api/admin/content/testimonials/999999/published"))
                            .contentType(MediaType.APPLICATION_JSON).content("{\"published\":true}"))
                    .andExpect(status().isNotFound());

            assertThat(testimonialRepository.findById(review.getId()).orElseThrow().getPublished()).isFalse();
        }

        @Test
        void adminCreatesTestimonialWithoutPhoto() throws Exception {
            mockMvc.perform(as(adminToken, post("/api/admin/content/testimonials"))
                            .contentType(MediaType.APPLICATION_JSON)
                            .content("{\"authorName\":\"Ann\",\"location\":\"Joondalup\",\"quote\":\"Great job\",\"rating\":4,\"photoUrl\":\"\",\"displayOrder\":0,\"published\":true}"))
                    .andExpect(status().isCreated())
                    .andExpect(jsonPath("$.data.rating").value(4))
                    .andExpect(jsonPath("$.data.photoUrl").doesNotExist());
        }
    }

    @Nested
    class SiteSettings {

        @Test
        void adminUpdatesSettingsAndVisitorsSeeTheChange() throws Exception {
            mockMvc.perform(as(adminToken, put("/api/admin/content/settings"))
                            .contentType(MediaType.APPLICATION_JSON)
                            .content("{\"phone\":\" 0400 111 222 \",\"instagram_url\":\"https://instagram.com/foskong\"}"))
                    .andExpect(status().isOk())
                    .andExpect(jsonPath("$.data.phone").value("0400 111 222"));

            mockMvc.perform(get("/api/content/settings"))
                    .andExpect(jsonPath("$.data.phone").value("0400 111 222"))
                    .andExpect(jsonPath("$.data.instagram_url").value("https://instagram.com/foskong"))
                    .andExpect(jsonPath("$.data.email").value("drdrinchhendorji@gmail.com"));
        }

        @Test
        void unknownKeyRejectsTheWholeUpdate() throws Exception {
            mockMvc.perform(as(adminToken, put("/api/admin/content/settings"))
                            .contentType(MediaType.APPLICATION_JSON)
                            .content("{\"phone\":\"0400 999 999\",\"secret_key\":\"x\"}"))
                    .andExpect(status().isBadRequest());

            assertThat(siteSettingRepository.findById("phone").orElseThrow().getValue()).isEqualTo("0451 270 951");
            assertThat(siteSettingRepository.existsById("secret_key")).isFalse();
        }

        @Test
        void adminAddsTikTokAndYouTubeLinksAndVisitorsSeeThem() throws Exception {
            mockMvc.perform(get("/api/content/settings"))
                    .andExpect(jsonPath("$.data.tiktok_url").value(""))
                    .andExpect(jsonPath("$.data.youtube_url").value(""));

            mockMvc.perform(as(adminToken, put("/api/admin/content/settings"))
                            .contentType(MediaType.APPLICATION_JSON)
                            .content("{\"tiktok_url\":\" https://www.tiktok.com/@foskong \",\"youtube_url\":\"https://www.youtube.com/@foskong\"}"))
                    .andExpect(status().isOk());

            mockMvc.perform(get("/api/content/settings"))
                    .andExpect(jsonPath("$.data.tiktok_url").value("https://www.tiktok.com/@foskong"))
                    .andExpect(jsonPath("$.data.youtube_url").value("https://www.youtube.com/@foskong"));
        }

        @Test
        void tikTokAndYouTubeLinksMustBeHttps() throws Exception {
            mockMvc.perform(as(adminToken, put("/api/admin/content/settings"))
                            .contentType(MediaType.APPLICATION_JSON)
                            .content("{\"tiktok_url\":\"javascript:alert(1)\"}"))
                    .andExpect(status().isBadRequest());
            mockMvc.perform(as(adminToken, put("/api/admin/content/settings"))
                            .contentType(MediaType.APPLICATION_JSON)
                            .content("{\"youtube_url\":\"http://youtube.com/foskong\"}"))
                    .andExpect(status().isBadRequest());

            assertThat(siteSettingRepository.existsById("tiktok_url")).isFalse();
            assertThat(siteSettingRepository.existsById("youtube_url")).isFalse();
        }

        @Test
        void socialLinksMustBeHttps() throws Exception {
            mockMvc.perform(as(adminToken, put("/api/admin/content/settings"))
                            .contentType(MediaType.APPLICATION_JSON)
                            .content("{\"facebook_url\":\"javascript:alert(1)\"}"))
                    .andExpect(status().isBadRequest());

            assertThat(siteSettingRepository.findById("facebook_url").orElseThrow().getValue()).isEmpty();
        }
    }

    @Nested
    class Uploads {

        @Test
        void adminUploadsImageToUploadThing() throws Exception {
            UploadThingUploadResponse response = new UploadThingUploadResponse();
            response.setSuccess(true);
            response.setFileKey("key123");
            when(uploadThingScriptService.uploadFile(any(), eq("content"), eq("image/jpeg"))).thenReturn(response);

            mockMvc.perform(as(adminToken, multipart("/api/admin/content/uploads")
                            .file(new MockMultipartFile("file", "tile.jpg", "image/jpeg", new byte[]{1, 2, 3}))))
                    .andExpect(status().isOk())
                    .andExpect(jsonPath("$.data.url").value("https://utfs.io/f/key123"));
        }

        @Test
        void disallowedFileTypeIsRejectedWithoutCallingUploadThing() throws Exception {
            mockMvc.perform(as(adminToken, multipart("/api/admin/content/uploads")
                            .file(new MockMultipartFile("file", "notes.html", "text/html", "<script>".getBytes()))))
                    .andExpect(status().isBadRequest());

            verify(uploadThingScriptService, never()).uploadFile(any(), anyString(), anyString());
        }

        @Test
        void customerCannotUpload() throws Exception {
            mockMvc.perform(as(userToken, multipart("/api/admin/content/uploads")
                            .file(new MockMultipartFile("file", "tile.jpg", "image/jpeg", new byte[]{1}))))
                    .andExpect(status().isForbidden());

            verify(uploadThingScriptService, never()).uploadFile(any(), anyString(), anyString());
        }

        @Test
        void failedCloudUploadIsReportedAsServerError() throws Exception {
            UploadThingUploadResponse response = new UploadThingUploadResponse();
            response.setSuccess(false);
            response.setError("quota exceeded");
            when(uploadThingScriptService.uploadFile(any(), anyString(), anyString())).thenReturn(response);

            mockMvc.perform(as(adminToken, multipart("/api/admin/content/uploads")
                            .file(new MockMultipartFile("file", "tile.png", "image/png", new byte[]{1}))))
                    .andExpect(status().isInternalServerError());
        }
    }

    @Nested
    class ServiceManagement {

        @Test
        void visitorSeesSeededPublishedServicesInOrder() throws Exception {
            mockMvc.perform(get("/api/content/services"))
                    .andExpect(status().isOk())
                    .andExpect(jsonPath("$.data.length()").value(5))
                    .andExpect(jsonPath("$.data[0].slug").value("tiling-renovation"))
                    .andExpect(jsonPath("$.data[1].idealFor[0]").value("Bathrooms"));
        }

        @Test
        void adminCreatesServiceWithGeneratedIdThatSurvivesRenaming() throws Exception {
            String body = mockMvc.perform(as(adminToken, post("/api/admin/content/services"))
                            .contentType(MediaType.APPLICATION_JSON).content(VALID_SERVICE))
                    .andExpect(status().isCreated())
                    .andExpect(jsonPath("$.data.slug").value("bathroom-renovation-and-repairs"))
                    .andExpect(jsonPath("$.data.idealFor.length()").value(2))
                    .andExpect(jsonPath("$.data.idealFor[1]").value("Main bathrooms"))
                    .andReturn().getResponse().getContentAsString();
            long id = idFrom(body);

            mockMvc.perform(as(adminToken, put("/api/admin/content/services/" + id))
                            .contentType(MediaType.APPLICATION_JSON)
                            .content(VALID_SERVICE.replace("Bathroom Renovation & Repairs", "Ensuite Makeovers")))
                    .andExpect(status().isOk())
                    .andExpect(jsonPath("$.data.title").value("Ensuite Makeovers"))
                    .andExpect(jsonPath("$.data.slug").value("bathroom-renovation-and-repairs"));

            mockMvc.perform(as(adminToken, post("/api/admin/content/services"))
                            .contentType(MediaType.APPLICATION_JSON).content(VALID_SERVICE))
                    .andExpect(status().isCreated())
                    .andExpect(jsonPath("$.data.slug").value("bathroom-renovation-and-repairs-2"));
        }

        @Test
        void hiddenServiceIsNotShownToVisitors() throws Exception {
            mockMvc.perform(as(adminToken, post("/api/admin/content/services"))
                            .contentType(MediaType.APPLICATION_JSON)
                            .content(VALID_SERVICE.replace("\"published\":true", "\"published\":false")))
                    .andExpect(status().isCreated());

            mockMvc.perform(get("/api/content/services"))
                    .andExpect(jsonPath("$.data[*].title", not(hasItem("Bathroom Renovation & Repairs"))));
        }

        @Test
        void invalidServiceIsRejectedAndNothingIsCreated() throws Exception {
            long before = serviceRepository.count();

            mockMvc.perform(as(adminToken, post("/api/admin/content/services"))
                            .contentType(MediaType.APPLICATION_JSON).content(VALID_SERVICE.replace("\"Bath\"", "\"Skull\"")))
                    .andExpect(status().isBadRequest());
            mockMvc.perform(as(adminToken, post("/api/admin/content/services"))
                            .contentType(MediaType.APPLICATION_JSON).content(VALID_SERVICE.replace("https://utfs.io/f/bath", "javascript:alert(1)")))
                    .andExpect(status().isBadRequest());
            mockMvc.perform(as(adminToken, post("/api/admin/content/services"))
                            .contentType(MediaType.APPLICATION_JSON).content(VALID_SERVICE.replace("\"Porcelain\"", "\"\"")))
                    .andExpect(status().isBadRequest());

            assertThat(serviceRepository.count()).isEqualTo(before);
        }

        @Test
        void serviceWithBookingsCannotBeDeleted() throws Exception {
            var waterproofing = serviceRepository.findAll().stream()
                    .filter(service -> service.getSlug().equals("waterproofing")).findFirst().orElseThrow();
            bookingRepository.save(Booking.builder()
                    .bookingRef("BK-TEST-1")
                    .serviceId("waterproofing")
                    .jobSize(JobSize.values()[0])
                    .timeSlot(TimeSlot.values()[0])
                    .preferredDate(LocalDate.now().plusDays(5))
                    .suburb("Perth")
                    .postcode("6000")
                    .customerPhone("0412345678")
                    .user(userRepository.findAll().get(0))
                    .build());

            mockMvc.perform(as(adminToken, delete("/api/admin/content/services/" + waterproofing.getId())))
                    .andExpect(status().isConflict())
                    .andExpect(jsonPath("$.error.code").value("SERVICE_IN_USE"));

            assertThat(serviceRepository.existsById(waterproofing.getId())).isTrue();
        }

        @Test
        void unusedServiceCanBeDeleted() throws Exception {
            var grouting = serviceRepository.findAll().stream()
                    .filter(service -> service.getSlug().equals("grouting")).findFirst().orElseThrow();

            mockMvc.perform(as(adminToken, delete("/api/admin/content/services/" + grouting.getId())))
                    .andExpect(status().isNoContent());

            assertThat(serviceRepository.existsById(grouting.getId())).isFalse();
        }

        @Test
        void customerCannotManageServices() throws Exception {
            long before = serviceRepository.count();

            mockMvc.perform(as(userToken, post("/api/admin/content/services"))
                            .contentType(MediaType.APPLICATION_JSON).content(VALID_SERVICE))
                    .andExpect(status().isForbidden());
            mockMvc.perform(post("/api/admin/content/services")
                            .contentType(MediaType.APPLICATION_JSON).content(VALID_SERVICE))
                    .andExpect(status().isForbidden());

            assertThat(serviceRepository.count()).isEqualTo(before);
        }
    }

    @Nested
    class GalleryCategoryManagement {

        @Test
        void visitorSeesCategoriesWithStableLinks() throws Exception {
            mockMvc.perform(get("/api/content/gallery-categories"))
                    .andExpect(status().isOk())
                    .andExpect(jsonPath("$.data.length()").value(5))
                    .andExpect(jsonPath("$.data[3].name").value("Corridors & Stairs"))
                    .andExpect(jsonPath("$.data[3].slug").value("steps-walkways"));
        }

        @Test
        void adminAddsCategoryAndCanFileGalleryItemsUnderIt() throws Exception {
            mockMvc.perform(as(adminToken, post("/api/admin/content/gallery-categories"))
                            .contentType(MediaType.APPLICATION_JSON).content("{\"name\":\"Outdoor & Pools\",\"displayOrder\":6}"))
                    .andExpect(status().isCreated())
                    .andExpect(jsonPath("$.data.slug").value("outdoor-and-pools"));

            mockMvc.perform(as(adminToken, post("/api/admin/content/gallery"))
                            .contentType(MediaType.APPLICATION_JSON).content(VALID_GALLERY.replace("\"Bathroom\"", "\"outdoor & pools\"")))
                    .andExpect(status().isCreated())
                    .andExpect(jsonPath("$.data.category").value("Outdoor & Pools"));
        }

        @Test
        void galleryItemWithUnknownCategoryIsRejected() throws Exception {
            long before = galleryItemRepository.count();

            mockMvc.perform(as(adminToken, post("/api/admin/content/gallery"))
                            .contentType(MediaType.APPLICATION_JSON).content(VALID_GALLERY.replace("\"Bathroom\"", "\"Garage\"")))
                    .andExpect(status().isBadRequest())
                    .andExpect(jsonPath("$.error.code").value("INVALID_CATEGORY"));

            assertThat(galleryItemRepository.count()).isEqualTo(before);
        }

        @Test
        void duplicateCategoryNameIsAConflict() throws Exception {
            long before = categoryRepository.count();

            mockMvc.perform(as(adminToken, post("/api/admin/content/gallery-categories"))
                            .contentType(MediaType.APPLICATION_JSON).content("{\"name\":\"kitchen\",\"displayOrder\":9}"))
                    .andExpect(status().isConflict())
                    .andExpect(jsonPath("$.error.code").value("CATEGORY_EXISTS"));

            assertThat(categoryRepository.count()).isEqualTo(before);
        }

        @Test
        void renamingCategoryMovesItsGalleryItemsAndKeepsTheLink() throws Exception {
            var kitchen = categoryRepository.findByNameIgnoreCase("Kitchen").orElseThrow();
            long kitchenItems = galleryItemRepository.findAll().stream().filter(item -> item.getCategory().equals("Kitchen")).count();

            mockMvc.perform(as(adminToken, put("/api/admin/content/gallery-categories/" + kitchen.getId()))
                            .contentType(MediaType.APPLICATION_JSON).content("{\"name\":\"Kitchens & Splashbacks\",\"displayOrder\":2}"))
                    .andExpect(status().isOk())
                    .andExpect(jsonPath("$.data.slug").value("kitchens"));

            assertThat(galleryItemRepository.findAll().stream().filter(item -> item.getCategory().equals("Kitchens & Splashbacks")).count())
                    .isEqualTo(kitchenItems).isPositive();
            assertThat(galleryItemRepository.existsByCategory("Kitchen")).isFalse();
        }

        @Test
        void categoryInUseCannotBeDeletedButEmptyOneCan() throws Exception {
            var bathroom = categoryRepository.findByNameIgnoreCase("Bathroom").orElseThrow();
            mockMvc.perform(as(adminToken, delete("/api/admin/content/gallery-categories/" + bathroom.getId())))
                    .andExpect(status().isConflict())
                    .andExpect(jsonPath("$.error.code").value("CATEGORY_IN_USE"));
            assertThat(categoryRepository.existsById(bathroom.getId())).isTrue();

            String body = mockMvc.perform(as(adminToken, post("/api/admin/content/gallery-categories"))
                            .contentType(MediaType.APPLICATION_JSON).content("{\"name\":\"Laundry\",\"displayOrder\":7}"))
                    .andReturn().getResponse().getContentAsString();
            long id = idFrom(body);
            mockMvc.perform(as(adminToken, delete("/api/admin/content/gallery-categories/" + id)))
                    .andExpect(status().isNoContent());
            assertThat(categoryRepository.existsById(id)).isFalse();
        }

        @Test
        void categoryNamedLikeABuiltInFilterGetsADistinctLink() throws Exception {
            mockMvc.perform(as(adminToken, post("/api/admin/content/gallery-categories"))
                            .contentType(MediaType.APPLICATION_JSON).content("{\"name\":\"Video\",\"displayOrder\":8}"))
                    .andExpect(status().isCreated())
                    .andExpect(jsonPath("$.data.slug").value("video-2"));
        }

        @Test
        void customerCannotManageCategories() throws Exception {
            long before = categoryRepository.count();

            mockMvc.perform(as(userToken, post("/api/admin/content/gallery-categories"))
                            .contentType(MediaType.APPLICATION_JSON).content("{\"name\":\"Garage\",\"displayOrder\":1}"))
                    .andExpect(status().isForbidden());

            assertThat(categoryRepository.count()).isEqualTo(before);
        }
    }

    @Nested
    class NotificationSwitch {

        @Test
        void emailNotificationsAreOnByDefault() throws Exception {
            mockMvc.perform(as(adminToken, get("/api/admin/settings/notifications")))
                    .andExpect(status().isOk())
                    .andExpect(jsonPath("$.data.emailEnabled").value(true));
        }

        @Test
        void adminCanSwitchEmailNotificationsOffAndOn() throws Exception {
            mockMvc.perform(as(adminToken, put("/api/admin/settings/notifications"))
                            .contentType(MediaType.APPLICATION_JSON).content("{\"emailEnabled\":false}"))
                    .andExpect(status().isOk())
                    .andExpect(jsonPath("$.data.emailEnabled").value(false));
            mockMvc.perform(as(adminToken, get("/api/admin/settings/notifications")))
                    .andExpect(jsonPath("$.data.emailEnabled").value(false));

            mockMvc.perform(as(adminToken, put("/api/admin/settings/notifications"))
                            .contentType(MediaType.APPLICATION_JSON).content("{\"emailEnabled\":true}"))
                    .andExpect(jsonPath("$.data.emailEnabled").value(true));
        }

        @Test
        void missingValueIsRejectedAndNothingChanges() throws Exception {
            mockMvc.perform(as(adminToken, put("/api/admin/settings/notifications"))
                            .contentType(MediaType.APPLICATION_JSON).content("{}"))
                    .andExpect(status().isBadRequest());

            mockMvc.perform(as(adminToken, get("/api/admin/settings/notifications")))
                    .andExpect(jsonPath("$.data.emailEnabled").value(true));
        }

        @Test
        void onlyAdminsCanReadOrChangeTheSwitch() throws Exception {
            mockMvc.perform(as(userToken, put("/api/admin/settings/notifications"))
                            .contentType(MediaType.APPLICATION_JSON).content("{\"emailEnabled\":false}"))
                    .andExpect(status().isForbidden());
            mockMvc.perform(put("/api/admin/settings/notifications")
                            .contentType(MediaType.APPLICATION_JSON).content("{\"emailEnabled\":false}"))
                    .andExpect(status().isForbidden());
            mockMvc.perform(as(userToken, get("/api/admin/settings/notifications")))
                    .andExpect(status().isForbidden());

            mockMvc.perform(as(adminToken, get("/api/admin/settings/notifications")))
                    .andExpect(jsonPath("$.data.emailEnabled").value(true));
        }

        @Test
        void switchIsNotExposedInPublicSiteDetailsOrEditableThroughThem() throws Exception {
            mockMvc.perform(get("/api/content/settings"))
                    .andExpect(jsonPath("$.data.email_notifications_enabled").doesNotExist());
            mockMvc.perform(as(adminToken, put("/api/admin/content/settings"))
                            .contentType(MediaType.APPLICATION_JSON).content("{\"email_notifications_enabled\":\"false\"}"))
                    .andExpect(status().isBadRequest());
        }
    }
}
