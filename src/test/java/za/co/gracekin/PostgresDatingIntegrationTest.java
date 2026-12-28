package za.co.gracekin;

import java.time.LocalDate;
import java.util.UUID;
import java.util.concurrent.*;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.test.context.DynamicPropertyRegistry;
import org.springframework.test.context.DynamicPropertySource;
import org.springframework.test.web.servlet.MockMvc;
import org.testcontainers.containers.PostgreSQLContainer;
import org.testcontainers.junit.jupiter.Container;
import org.testcontainers.junit.jupiter.Testcontainers;
import za.co.gracekin.discovery.*;
import za.co.gracekin.member.*;

import static org.junit.jupiter.api.Assertions.*;
import static org.hamcrest.Matchers.containsString;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestBuilders.formLogin;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.*;
import static org.springframework.security.test.web.servlet.response.SecurityMockMvcResultMatchers.authenticated;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;
import static za.co.gracekin.discovery.Swipe.Direction.*;
import static za.co.gracekin.discovery.DiscoveryService.Outcome.*;

@SpringBootTest
@AutoConfigureMockMvc
@Testcontainers(disabledWithoutDocker=true)
class PostgresDatingIntegrationTest {
    @Container static final PostgreSQLContainer<?> POSTGRES = new PostgreSQLContainer<>("postgres:16-alpine");
    @DynamicPropertySource static void postgres(DynamicPropertyRegistry registry) {
        registry.add("spring.datasource.url",POSTGRES::getJdbcUrl);
        registry.add("spring.datasource.username",POSTGRES::getUsername);
        registry.add("spring.datasource.password",POSTGRES::getPassword);
    }
    @Autowired MemberService memberService;
    @Autowired MemberRepository members;
    @Autowired DiscoveryService discovery;
    @Autowired SwipeRepository swipes;
    @Autowired MatchRepository matches;
    @Autowired PasswordEncoder passwords;
    @Autowired MockMvc mvc;
    private static final String PASSWORD="TestOnly-Password-2026";

    private RegistrationForm registration(String name,boolean visible) {
        var f=new RegistrationForm();
        f.setEmail(UUID.randomUUID()+"@example.test");f.setPassword(PASSWORD);
        f.setBirthDate(LocalDate.now().minusYears(30));f.setAdultConsent(true);
        f.setDisplayName(name);f.setCity("Johannesburg");f.setDenomination("Non-denominational");
        f.setIntention("Marriage minded");f.setInterests("Reading, worship");f.setDiscoverable(visible);
        return f;
    }
    private Member create(String name){return memberService.register(registration(name,true));}

    @Test void persistedRegistrationAuthenticatesAndProfileUpdates() throws Exception {
        var f=registration("Member One",true);
        var m=memberService.register(f);
        assertNotEquals(PASSWORD,m.getPasswordHash());assertTrue(passwords.matches(PASSWORD,m.getPasswordHash()));
        assertTrue(members.findByEmail(f.getEmail()).isPresent());
        mvc.perform(formLogin("/login").user("email",f.getEmail()).password("password",PASSWORD))
            .andExpect(authenticated().withUsername(f.getEmail())).andExpect(redirectedUrl("/dashboard"));
        var update=memberService.profile(f.getEmail());update.setCity("Pretoria");update.setDiscoverable(false);
        memberService.update(f.getEmail(),update);
        assertEquals("Pretoria",members.findById(m.getId()).orElseThrow().getCity());
        assertFalse(discovery.discover(f.getEmail()).discoverable());
    }
    @Test void reciprocalLikesPersistExactlyOneMatchAndRepeatIsIdempotent(){
        var a=create("Member A");var b=create("Member B");
        assertEquals(LIKED,discovery.swipe(a.getEmail(),b.getId(),LIKE).outcome());
        assertFalse(matches.existsByMemberLowIdAndMemberHighId(Math.min(a.getId(),b.getId()),Math.max(a.getId(),b.getId())));
        assertEquals(MATCHED,discovery.swipe(b.getEmail(),a.getId(),LIKE).outcome());
        assertEquals(ALREADY_DECIDED,discovery.swipe(a.getEmail(),b.getId(),PASS).outcome());
        assertTrue(matches.existsByMemberLowIdAndMemberHighId(Math.min(a.getId(),b.getId()),Math.max(a.getId(),b.getId())));
        assertTrue(discovery.discover(a.getEmail()).matches().stream().anyMatch(p->p.id()==b.getId()));
        assertTrue(discovery.discover(b.getEmail()).matches().stream().anyMatch(p->p.id()==a.getId()));
    }
    @Test void concurrentReciprocalLikesProduceOneCanonicalMatch() throws Exception {
        var a=create("Concurrent A");var b=create("Concurrent B");
        var start=new CountDownLatch(1);
        try(var executor=Executors.newFixedThreadPool(2)){
            var x=executor.submit(()->{start.await();return discovery.swipe(a.getEmail(),b.getId(),LIKE).outcome();});
            var y=executor.submit(()->{start.await();return discovery.swipe(b.getEmail(),a.getId(),LIKE).outcome();});
            start.countDown();
            var first=x.get(20,TimeUnit.SECONDS);var second=y.get(20,TimeUnit.SECONDS);
            assertTrue((first==LIKED && second==MATCHED)||(first==MATCHED && second==LIKED));
        }
        assertTrue(matches.existsByMemberLowIdAndMemberHighId(Math.min(a.getId(),b.getId()),Math.max(a.getId(),b.getId())));
    }
    @Test void passesResetAndForbiddenTargetsRejected(){
        var a=create("Pass A");var b=create("Pass B");var hidden=memberService.register(registration("Hidden",false));
        assertEquals(PASSED,discovery.swipe(a.getEmail(),b.getId(),PASS).outcome());
        assertTrue(swipes.findByActorIdAndTargetId(a.getId(),b.getId()).isPresent());
        discovery.resetPassed(a.getEmail());
        assertTrue(swipes.findByActorIdAndTargetId(a.getId(),b.getId()).isEmpty());
        assertThrows(IllegalArgumentException.class,()->discovery.swipe(a.getEmail(),a.getId(),LIKE));
        assertThrows(IllegalArgumentException.class,()->discovery.swipe(a.getEmail(),hidden.getId(),LIKE));
    }
    @Test void rejectsUnderageAndDuplicateEmail(){
        var f=registration("Too young",true);f.setBirthDate(LocalDate.now().minusYears(17));
        assertThrows(IllegalArgumentException.class,()->memberService.register(f));
        var valid=registration("Unique",true);memberService.register(valid);
        assertThrows(org.springframework.dao.DataIntegrityViolationException.class,()->memberService.register(valid));
    }
    @Test void protectedRoutesAndCsrfAndRenderedDiscovery() throws Exception {
        var a=create("Web member");var b=create("Web target");
        var actor=user(a.getEmail()).roles("MEMBER");
        mvc.perform(get("/discover")).andExpect(status().is3xxRedirection()).andExpect(redirectedUrlPattern("**/login"));
        mvc.perform(get("/register")).andExpect(status().isOk()).andExpect(content().string(containsString("Create your profile")));
        mvc.perform(get("/discover").with(actor)).andExpect(status().isOk()).andExpect(content().string(containsString("Swipe right to like")));
        mvc.perform(post("/discover/swipe").with(actor).param("profileId",b.getId().toString()).param("direction","LIKE")).andExpect(status().isForbidden());
        mvc.perform(post("/discover/swipe").with(actor).with(csrf()).param("profileId",b.getId().toString()).param("direction","LIKE")).andExpect(redirectedUrl("/discover"));
    }
}
