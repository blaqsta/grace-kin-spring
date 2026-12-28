package za.co.gracekin;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.test.web.servlet.MockMvc;

import static org.hamcrest.Matchers.containsString;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestBuilders.formLogin;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestBuilders.logout;
import static org.springframework.security.test.web.servlet.response.SecurityMockMvcResultMatchers.authenticated;
import static org.springframework.security.test.web.servlet.response.SecurityMockMvcResultMatchers.unauthenticated;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.user;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

@SpringBootTest(properties = {
    "grace.login.email=demo@gracekin.example",
    "grace.login.password=TestOnly-Password-2026"
})
@AutoConfigureMockMvc
class LoginFlowTest {
    @Autowired MockMvc mvc;

    @Test
    void loginPageIsPublicAndHasCsrfField() throws Exception {
        mvc.perform(get("/login")).andExpect(status().isOk())
            .andExpect(content().string(containsString("Welcome back.")))
            .andExpect(content().string(containsString("name=\"_csrf\"")));
    }

    @Test
    void dashboardRequiresAuthentication() throws Exception {
        mvc.perform(get("/dashboard"))
            .andExpect(status().is3xxRedirection())
            .andExpect(redirectedUrlPattern("**/login"));
    }

    @Test
    void validCredentialsAuthenticate() throws Exception {
        mvc.perform(formLogin("/login")
                .user("email", "demo@gracekin.example")
                .password("password", "TestOnly-Password-2026"))
            .andExpect(authenticated().withUsername("demo@gracekin.example"))
            .andExpect(redirectedUrl("/dashboard"));
    }

    @Test
    void invalidCredentialsShowGenericFailure() throws Exception {
        mvc.perform(formLogin("/login")
                .user("email", "demo@gracekin.example")
                .password("password", "incorrect"))
            .andExpect(unauthenticated())
            .andExpect(redirectedUrl("/login?error"));
    }

    @Test
    void missingCsrfTokenIsRejected() throws Exception {
        mvc.perform(post("/login")
                .param("email", "demo@gracekin.example")
                .param("password", "TestOnly-Password-2026"))
            .andExpect(status().isForbidden());
    }

    @Test
    void authenticatedMemberCanViewDashboard() throws Exception {
        mvc.perform(get("/dashboard").with(user("demo@gracekin.example").roles("MEMBER")))
            .andExpect(status().isOk())
            .andExpect(content().string(containsString("demo@gracekin.example")));
    }

    @Test
    void logoutClearsAuthentication() throws Exception {
        mvc.perform(logout("/logout"))
            .andExpect(unauthenticated())
            .andExpect(redirectedUrl("/login?logout"));
    }
}
