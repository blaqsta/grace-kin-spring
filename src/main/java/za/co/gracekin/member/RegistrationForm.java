package za.co.gracekin.member;
import jakarta.validation.constraints.*;
import java.time.LocalDate;
import org.springframework.format.annotation.DateTimeFormat;
public class RegistrationForm extends ProfileForm {
    @NotBlank @Email @Size(max=254) private String email="";
    @NotBlank @Size(min=12,max=72) private String password="";
    @NotNull @Past @DateTimeFormat(iso=DateTimeFormat.ISO.DATE) private LocalDate birthDate;
    @AssertTrue(message="Confirm that you are at least 18 and agree to create a dating profile.") private boolean adultConsent;
    public String getEmail(){return email;} public void setEmail(String v){email=v;}
    public String getPassword(){return password;} public void setPassword(String v){password=v;}
    public LocalDate getBirthDate(){return birthDate;} public void setBirthDate(LocalDate v){birthDate=v;}
    public boolean isAdultConsent(){return adultConsent;} public void setAdultConsent(boolean v){adultConsent=v;}
}
