package za.co.gracekin.web;
import java.security.Principal;
import jakarta.validation.Valid;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.validation.BindingResult;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;
import za.co.gracekin.member.*;

@Controller
public class MemberController {
    private final MemberService service;
    public MemberController(MemberService service){this.service=service;}
    @GetMapping("/register")
    public String registerPage(Principal principal,Model model){
        if(principal!=null)return "redirect:/dashboard";
        model.addAttribute("form",new RegistrationForm()); return "register";
    }
    @PostMapping("/register")
    public String register(Principal principal,@Valid @ModelAttribute("form") RegistrationForm form,
                           BindingResult errors,RedirectAttributes redirect){
        if(principal!=null)return "redirect:/dashboard";
        if(errors.hasErrors())return "register";
        try{service.register(form);}
        catch(IllegalArgumentException ex){errors.reject("registration.invalid",ex.getMessage());return "register";}
        catch(DataIntegrityViolationException ex){errors.reject("registration.unavailable","Unable to create an account with these details. Try signing in or using another email.");return "register";}
        redirect.addFlashAttribute("registered",true);return "redirect:/login";
    }
    @GetMapping("/profile")
    public String profile(Principal principal,Model model){
        model.addAttribute("form",service.profile(principal.getName()));return "profile";
    }
    @PostMapping("/profile")
    public String update(Principal principal,@Valid @ModelAttribute("form") ProfileForm form,BindingResult errors,RedirectAttributes redirect){
        if(errors.hasErrors())return "profile";
        service.update(principal.getName(),form);redirect.addFlashAttribute("saved",true);return "redirect:/profile";
    }
}
