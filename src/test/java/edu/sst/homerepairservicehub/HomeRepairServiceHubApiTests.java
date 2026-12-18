package edu.sst.homerepairservicehub;

import com.fasterxml.jackson.databind.ObjectMapper;
import edu.sst.homerepairservicehub.repository.CustomerProfileRepository;
import edu.sst.homerepairservicehub.repository.RepairRequestRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.http.MediaType;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.MvcResult;

import java.util.List;
import java.util.Map;

import static org.hamcrest.Matchers.containsString;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.hamcrest.Matchers.hasSize;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.patch;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.header;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@SpringBootTest
@AutoConfigureMockMvc
@ActiveProfiles("test")
class HomeRepairServiceHubApiTests {

    @Autowired
    MockMvc mvc;
    @Autowired
    ObjectMapper mapper;
    @Autowired
    CustomerProfileRepository profiles;
    @Autowired
    RepairRequestRepository requests;

    @BeforeEach
    void cleanDatabase() {
        requests.deleteAll();
        profiles.deleteAll();
    }

    // ---------- helpers ----------

    private String json(Object value) throws Exception {
        return mapper.writeValueAsString(value);
    }

    private long idOf(MvcResult result) throws Exception {
        return mapper.readTree(result.getResponse().getContentAsString()).get("id").asLong();
    }

    private long createProfile(String name, String email, String description, List<String> tags) throws Exception {
        MvcResult result = mvc.perform(post("/api/profiles")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(json(Map.of("name", name, "email", email,
                                "description", description, "areaTags", tags))))
                .andExpect(status().isCreated())
                .andReturn();
        return idOf(result);
    }

    private long createListing(String title, String description, List<String> tags, long ownerId) throws Exception {
        MvcResult result = mvc.perform(post("/api/listings")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(json(Map.of("title", title, "description", description,
                                "categoryTags", tags, "ownerId", ownerId))))
                .andExpect(status().isCreated())
                .andReturn();
        return idOf(result);
    }

    private long createSam() throws Exception {
        return createProfile("Sam Patel", "sam@example.test",
                "Customer in North District", List.of("north-district"));
    }

    // ---------- sample walkthrough from the lab ----------

    @Test
    void sampleWalkthrough() throws Exception {
        long samId = createSam();
        createListing("Leaking kitchen tap", "Kitchen tap leaks at the base", List.of("plumbing"), samId);

        mvc.perform(get("/api/profiles/search").param("tag", "north-district"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$", hasSize(1)))
                .andExpect(jsonPath("$[0].name").value("Sam Patel"));

        mvc.perform(get("/api/listings/search").param("tag", "plumbing"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$", hasSize(1)))
                .andExpect(jsonPath("$[0].title").value("Leaking kitchen tap"))
                .andExpect(jsonPath("$[0].ownerId").value(samId));

        mvc.perform(get("/api/listings/by-owner/{id}", samId))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$", hasSize(1)))
                .andExpect(jsonPath("$[0].description").value("Kitchen tap leaks at the base"));
    }

    // ---------- create / read ----------

    @Test
    void createReturns201WithLocationAndDtoFieldsOnly() throws Exception {
        MvcResult result = mvc.perform(post("/api/profiles")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(json(Map.of("name", "Sam Patel", "email", "Sam@Example.test",
                                "description", "Customer in North District",
                                "areaTags", List.of("north-district")))))
                .andExpect(status().isCreated())
                .andExpect(header().string("Location", containsString("/api/profiles/")))
                .andExpect(jsonPath("$.id").isNumber())
                .andExpect(jsonPath("$.email").value("sam@example.test"))
                .andExpect(jsonPath("$.listings").doesNotExist())
                .andReturn();
        long id = idOf(result);

        mvc.perform(get("/api/profiles/{id}", id))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.areaTags[0]").value("north-district"));
        mvc.perform(get("/api/profiles"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$", hasSize(1)));
    }

    @Test
    void listingResponseExposesOwnerIdNotOwnerEntity() throws Exception {
        long samId = createSam();
        long listingId = createListing("Leaking kitchen tap", "Kitchen tap leaks at the base",
                List.of("plumbing"), samId);

        mvc.perform(get("/api/listings/{id}", listingId))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.ownerId").value(samId))
                .andExpect(jsonPath("$.owner").doesNotExist());
        mvc.perform(get("/api/listings"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$", hasSize(1)));
    }

    // ---------- PUT / PATCH ----------

    @Test
    void putReplacesFullEditableState() throws Exception {
        long id = createSam();

        mvc.perform(put("/api/profiles/{id}", id)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(json(Map.of("name", "Samir Patel", "email", "samir@example.test",
                                "description", "Customer in South District", "areaTags", List.of()))))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.id").value(id))
                .andExpect(jsonPath("$.name").value("Samir Patel"))
                .andExpect(jsonPath("$.areaTags", hasSize(0)));
    }

    @Test
    void putWithMissingFieldIsRejected() throws Exception {
        long id = createSam();
        mvc.perform(put("/api/profiles/{id}", id)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(json(Map.of("name", "Samir Patel"))))
                .andExpect(status().isBadRequest());
    }

    @Test
    void patchChangesOnlySuppliedFieldsAndPreservesTheRest() throws Exception {
        long id = createSam();

        mvc.perform(patch("/api/profiles/{id}", id)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"description\":\"Customer in East District\"}"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.description").value("Customer in East District"))
                .andExpect(jsonPath("$.name").value("Sam Patel"))
                .andExpect(jsonPath("$.email").value("sam@example.test"))
                .andExpect(jsonPath("$.areaTags[0]").value("north-district"));
    }

    @Test
    void patchTreatsExplicitNullAsUnchanged() throws Exception {
        long id = createSam();

        mvc.perform(patch("/api/profiles/{id}", id)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"name\":null,\"email\":null,\"areaTags\":null,\"description\":\"Updated\"}"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.name").value("Sam Patel"))
                .andExpect(jsonPath("$.email").value("sam@example.test"))
                .andExpect(jsonPath("$.areaTags[0]").value("north-district"))
                .andExpect(jsonPath("$.description").value("Updated"));
    }

    @Test
    void patchWithEmptyTagListClearsTags() throws Exception {
        long id = createSam();
        mvc.perform(patch("/api/profiles/{id}", id)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"areaTags\":[]}"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.areaTags", hasSize(0)));
    }

    @Test
    void listingPutAndPatch() throws Exception {
        long samId = createSam();
        long otherId = createProfile("Ria Shah", "ria@example.test", "Customer in West District", List.of());
        long listingId = createListing("Leaking kitchen tap", "Kitchen tap leaks at the base",
                List.of("plumbing"), samId);

        mvc.perform(patch("/api/listings/{id}", listingId)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"title\":\"Leaking tap\"}"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.title").value("Leaking tap"))
                .andExpect(jsonPath("$.description").value("Kitchen tap leaks at the base"))
                .andExpect(jsonPath("$.categoryTags[0]").value("plumbing"))
                .andExpect(jsonPath("$.ownerId").value(samId));

        mvc.perform(put("/api/listings/{id}", listingId)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(json(Map.of("title", "Broken socket", "description", "Socket sparks",
                                "categoryTags", List.of("electrical"), "ownerId", otherId))))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.id").value(listingId))
                .andExpect(jsonPath("$.title").value("Broken socket"))
                .andExpect(jsonPath("$.categoryTags[0]").value("electrical"))
                .andExpect(jsonPath("$.ownerId").value(otherId));
    }

    // ---------- tag search ----------

    @Test
    void tagSearchIsCaseInsensitiveAndMatchesCompleteTagsOnly() throws Exception {
        long samId = createSam();
        createListing("Leaking kitchen tap", "Kitchen tap leaks at the base",
                List.of("Plumbing", "PLUMBING", "kitchen"), samId);

        mvc.perform(get("/api/listings/search").param("tag", "PlUmBiNg"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$", hasSize(1)));
        mvc.perform(get("/api/listings/search").param("tag", "plumb"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$", hasSize(0)));
        mvc.perform(get("/api/profiles/search").param("tag", "NORTH-DISTRICT"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$", hasSize(1)));
    }

    @Test
    void searchWithNoMatchesReturnsEmptyArray() throws Exception {
        createSam();
        mvc.perform(get("/api/profiles/search").param("tag", "nowhere"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$", hasSize(0)));
        mvc.perform(get("/api/listings/search").param("tag", "nothing"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$", hasSize(0)));
    }

    @Test
    void emptyListsReturnEmptyArray() throws Exception {
        mvc.perform(get("/api/profiles")).andExpect(status().isOk()).andExpect(jsonPath("$", hasSize(0)));
        mvc.perform(get("/api/listings")).andExpect(status().isOk()).andExpect(jsonPath("$", hasSize(0)));
    }

    // ---------- owner lookup ----------

    @Test
    void byOwnerReturnsOnlyThatOwnersListings() throws Exception {
        long samId = createSam();
        long riaId = createProfile("Ria Shah", "ria@example.test", "Customer in West District", List.of());
        createListing("Leaking kitchen tap", "Kitchen tap leaks at the base", List.of("plumbing"), samId);
        createListing("Squeaky door", "Front door squeaks", List.of("carpentry"), samId);
        createListing("Cracked tile", "Bathroom tile cracked", List.of("tiling"), riaId);

        mvc.perform(get("/api/listings/by-owner/{id}", samId))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$", hasSize(2)));
        mvc.perform(get("/api/listings/by-owner/{id}", riaId))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$", hasSize(1)));
    }

    @Test
    void byOwnerWithExistingOwnerAndNoListingsReturnsEmptyArray() throws Exception {
        long samId = createSam();
        mvc.perform(get("/api/listings/by-owner/{id}", samId))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$", hasSize(0)));
    }

    @Test
    void byOwnerWithUnknownOwnerIs404() throws Exception {
        mvc.perform(get("/api/listings/by-owner/{id}", 9999))
                .andExpect(status().isNotFound());
    }

    // ---------- errors ----------

    @Test
    void invalidProfileInputIs400() throws Exception {
        mvc.perform(post("/api/profiles").contentType(MediaType.APPLICATION_JSON)
                        .content(json(Map.of("name", " ", "email", "sam@example.test", "description", "x"))))
                .andExpect(status().isBadRequest());
        mvc.perform(post("/api/profiles").contentType(MediaType.APPLICATION_JSON)
                        .content(json(Map.of("name", "Sam", "email", "not-an-email", "description", "x"))))
                .andExpect(status().isBadRequest());
        mvc.perform(post("/api/profiles").contentType(MediaType.APPLICATION_JSON)
                        .content(json(Map.of("name", "Sam", "email", "sam@example.test", "description", "x",
                                "areaTags", List.of("ok", " ")))))
                .andExpect(status().isBadRequest());
        mvc.perform(post("/api/profiles").contentType(MediaType.APPLICATION_JSON).content("{ not json"))
                .andExpect(status().isBadRequest());
    }

    @Test
    void invalidListingInputIs400() throws Exception {
        long samId = createSam();
        // missing ownerId
        mvc.perform(post("/api/listings").contentType(MediaType.APPLICATION_JSON)
                        .content(json(Map.of("title", "Tap", "description", "Leaks"))))
                .andExpect(status().isBadRequest());
        // blank title
        mvc.perform(post("/api/listings").contentType(MediaType.APPLICATION_JSON)
                        .content(json(Map.of("title", "", "description", "Leaks", "ownerId", samId))))
                .andExpect(status().isBadRequest());
    }

    @Test
    void invalidPatchValueIs400() throws Exception {
        long id = createSam();
        mvc.perform(patch("/api/profiles/{id}", id).contentType(MediaType.APPLICATION_JSON)
                        .content("{\"name\":\"   \"}"))
                .andExpect(status().isBadRequest());
        mvc.perform(patch("/api/profiles/{id}", id).contentType(MediaType.APPLICATION_JSON)
                        .content("{\"email\":\"bad\"}"))
                .andExpect(status().isBadRequest());
    }

    @Test
    void invalidSearchAndPathInputIs400() throws Exception {
        mvc.perform(get("/api/profiles/search")).andExpect(status().isBadRequest());
        mvc.perform(get("/api/listings/search").param("tag", "  ")).andExpect(status().isBadRequest());
        mvc.perform(get("/api/profiles/abc")).andExpect(status().isBadRequest());
    }

    @Test
    void missingRecordsAre404() throws Exception {
        mvc.perform(get("/api/profiles/9999")).andExpect(status().isNotFound());
        mvc.perform(get("/api/listings/9999")).andExpect(status().isNotFound());
        mvc.perform(put("/api/profiles/9999").contentType(MediaType.APPLICATION_JSON)
                        .content(json(Map.of("name", "A", "email", "a@example.test",
                                "description", "d", "areaTags", List.of()))))
                .andExpect(status().isNotFound());
        mvc.perform(patch("/api/profiles/9999").contentType(MediaType.APPLICATION_JSON).content("{}"))
                .andExpect(status().isNotFound());
        mvc.perform(patch("/api/listings/9999").contentType(MediaType.APPLICATION_JSON).content("{}"))
                .andExpect(status().isNotFound());
    }

    @Test
    void listingForUnknownOwnerIs404() throws Exception {
        mvc.perform(post("/api/listings").contentType(MediaType.APPLICATION_JSON)
                        .content(json(Map.of("title", "Tap", "description", "Leaks",
                                "categoryTags", List.of("plumbing"), "ownerId", 9999))))
                .andExpect(status().isNotFound());
        assertEquals(0, requests.count(), "no listing should have been saved");
    }

    @Test
    void duplicateEmailIs409() throws Exception {
        createSam();
        long riaId = createProfile("Ria Shah", "ria@example.test", "Customer in West District", List.of());

        // create with the same email in a different case
        mvc.perform(post("/api/profiles").contentType(MediaType.APPLICATION_JSON)
                        .content(json(Map.of("name", "Other Sam", "email", "SAM@example.test",
                                "description", "dup", "areaTags", List.of()))))
                .andExpect(status().isConflict());

        // PUT onto another profile's email
        mvc.perform(put("/api/profiles/{id}", riaId).contentType(MediaType.APPLICATION_JSON)
                        .content(json(Map.of("name", "Ria Shah", "email", "sam@example.test",
                                "description", "d", "areaTags", List.of()))))
                .andExpect(status().isConflict());

        // PATCH onto another profile's email
        mvc.perform(patch("/api/profiles/{id}", riaId).contentType(MediaType.APPLICATION_JSON)
                        .content("{\"email\":\"sam@example.test\"}"))
                .andExpect(status().isConflict());

        // a profile may keep its own email
        mvc.perform(put("/api/profiles/{id}", riaId).contentType(MediaType.APPLICATION_JSON)
                        .content(json(Map.of("name", "Ria S.", "email", "RIA@example.test",
                                "description", "d", "areaTags", List.of()))))
                .andExpect(status().isOk());

        mvc.perform(get("/api/profiles")).andExpect(jsonPath("$", hasSize(2)));
    }
}
