package za.co.gracekin.member;
import java.nio.charset.StandardCharsets;
import java.time.LocalDate;
import java.util.Locale;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.security.crypto.password.PasswordEncoder;

@Service
public class MemberService {
    private final MemberRepository members;
    private final PasswordEncoder encoder;
    public MemberService(MemberRepository members,PasswordEncoder encoder){this.members=members;this.encoder=encoder;}
    public static String normalize(String email){return email.strip().toLowerCase(Locale.ROOT);}
    @Transactional
    public Member register(RegistrationForm form){
        if(!form.isAdultConsent()) throw new IllegalArgumentException("Please confirm your age and agreement to create a profile.");
        if(form.getBirthDate()==null || form.getBirthDate().isAfter(LocalDate.now().minusYears(18))
            || form.getBirthDate().isBefore(LocalDate.now().minusYears(120)))
            throw new IllegalArgumentException("Enter a valid date of birth; members must be 18 or older.");
        if(form.getPassword().getBytes(StandardCharsets.UTF_8).length>72)
            throw new IllegalArgumentException("Password must not exceed 72 UTF-8 bytes.");
        return members.saveAndFlush(new Member(normalize(form.getEmail()),encoder.encode(form.getPassword()),form.getBirthDate(),form));
    }
    @Transactional(readOnly=true)
    public ProfileForm profile(String email){return ProfileForm.from(require(email));}
    @Transactional
    public void update(String email,ProfileForm form){
        var member=members.lockById(requireId(email)).orElseThrow();
        member.updateProfile(form);
    }
    public long requireId(String email){return members.findIdByEmail(normalize(email)).orElseThrow();}
    public Member require(String email){return members.findByEmail(normalize(email)).orElseThrow();}
}
