package za.co.gracekin.web;
import java.security.Principal;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.server.ResponseStatusException;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;
import za.co.gracekin.discovery.DiscoveryService;
import za.co.gracekin.discovery.Swipe.Direction;

@Controller
public class DiscoveryController {
    private final DiscoveryService store;
    public DiscoveryController(DiscoveryService store) { this.store = store; }
    @GetMapping("/discover")
    public String discover(Principal principal, Model model) {
        var view = store.discover(principal.getName());
        model.addAttribute("profile",view.current());
        model.addAttribute("remaining",view.remaining());
        model.addAttribute("likes",view.likes());
        model.addAttribute("matches",view.matches());
        model.addAttribute("passedCount",view.passedCount());
        model.addAttribute("discoverable",view.discoverable());
        return "discover";
    }
    @PostMapping("/discover/swipe")
    public String swipe(Principal principal, @RequestParam("profileId") long profileId,
                        @RequestParam("direction") Direction direction, RedirectAttributes redirect) {
        DiscoveryService.SwipeResult result;
        try { result = store.swipe(principal.getName(),profileId,direction); }
        catch (IllegalArgumentException ex) { throw new ResponseStatusException(HttpStatus.BAD_REQUEST,"Profile unavailable"); }
        switch (result.outcome()) {
            case MATCHED -> redirect.addFlashAttribute("matchedProfile",result.profile());
            case LIKED -> redirect.addFlashAttribute("notice","Like saved for " + result.profile().name() + ".");
            case PASSED -> redirect.addFlashAttribute("notice","Profile passed.");
            case ALREADY_DECIDED -> redirect.addFlashAttribute("notice","That profile has already been reviewed.");
        }
        return "redirect:/discover";
    }
    @PostMapping("/discover/reset-passes")
    public String resetPassed(Principal principal, RedirectAttributes redirect) {
        store.resetPassed(principal.getName());
        redirect.addFlashAttribute("notice","Passed profiles restored. Your likes and matches are unchanged.");
        return "redirect:/discover";
    }
}
