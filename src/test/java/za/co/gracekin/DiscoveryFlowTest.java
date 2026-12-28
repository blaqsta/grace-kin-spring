package za.co.gracekin;

import java.util.UUID;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.test.web.servlet.MockMvc;
import static org.hamcrest.Matchers.containsString;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.*;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

@SpringBootTest(properties={"grace.login.email=demo@gracekin.example","grace.login.password=TestOnly-Password-2026"})
@AutoConfigureMockMvc
class DiscoveryFlowTest {
    @Autowired MockMvc mvc;
    @Test void discoverRequiresLogin() throws Exception {
        mvc.perform(get("/discover")).andExpect(status().is3xxRedirection()).andExpect(redirectedUrlPattern("**/login"));
    }
    @Test void discoverHasSwipeFormAndCsrf() throws Exception {
        mvc.perform(get("/discover").with(user(UUID.randomUUID().toString()).roles("MEMBER")))
            .andExpect(status().isOk()).andExpect(content().string(containsString("Thandi")))
            .andExpect(content().string(containsString("name=\"_csrf\"")))
            .andExpect(content().string(containsString("Swipe right to like")));
    }
    @Test void swipeRequiresAuthentication() throws Exception {
        mvc.perform(post("/discover/swipe").with(csrf()).param("profileId","1").param("direction","LIKE"))
            .andExpect(status().is3xxRedirection()).andExpect(redirectedUrlPattern("**/login"));
    }
    @Test void swipeRequiresCsrf() throws Exception {
        mvc.perform(post("/discover/swipe").with(user("csrf-test")).param("profileId","1").param("direction","LIKE"))
            .andExpect(status().isForbidden());
    }
    @Test void passAndMatchAdvanceQueue() throws Exception {
        var member = user(UUID.randomUUID().toString()).roles("MEMBER");
        mvc.perform(post("/discover/swipe").with(member).with(csrf()).param("profileId","1").param("direction","LIKE"))
            .andExpect(redirectedUrl("/discover")).andExpect(flash().attributeExists("matchedProfile"));
        mvc.perform(post("/discover/swipe").with(member).with(csrf()).param("profileId","2").param("direction","PASS"))
            .andExpect(redirectedUrl("/discover")).andExpect(flash().attributeExists("notice"));
        mvc.perform(get("/discover").with(member)).andExpect(status().isOk())
            .andExpect(content().string(containsString("Alicia"))).andExpect(content().string(containsString("4 left to discover")));
    }
    @Test void rejectsInvalidDirectionAndProfile() throws Exception {
        var member = user(UUID.randomUUID().toString());
        mvc.perform(post("/discover/swipe").with(member).with(csrf()).param("profileId","999").param("direction","LIKE")).andExpect(status().isBadRequest());
        mvc.perform(post("/discover/swipe").with(member).with(csrf()).param("profileId","1").param("direction","INVALID")).andExpect(status().isBadRequest());
    }
}
