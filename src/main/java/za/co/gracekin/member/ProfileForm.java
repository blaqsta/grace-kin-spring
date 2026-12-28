package za.co.gracekin.member;
import jakarta.validation.constraints.*;
public class ProfileForm {
    @NotBlank @Size(max=60) private String displayName="";
    @NotBlank @Size(max=80) private String city="";
    @NotNull @Size(max=80) private String denomination="";
    @NotBlank @Pattern(regexp="Marriage minded|Long-term relationship|Getting to know people")
    private String intention="Marriage minded";
    @NotNull @Size(max=1000) private String bio="";
    @NotNull @Size(max=250) private String interests="";
    private boolean discoverable;
    public String getDisplayName(){return displayName;} public void setDisplayName(String v){displayName=v;}
    public String getCity(){return city;} public void setCity(String v){city=v;}
    public String getDenomination(){return denomination;} public void setDenomination(String v){denomination=v;}
    public String getIntention(){return intention;} public void setIntention(String v){intention=v;}
    public String getBio(){return bio;} public void setBio(String v){bio=v;}
    public String getInterests(){return interests;} public void setInterests(String v){interests=v;}
    public boolean isDiscoverable(){return discoverable;} public void setDiscoverable(boolean v){discoverable=v;}
    public static ProfileForm from(Member m){
        var f=new ProfileForm(); f.setDisplayName(m.getDisplayName()); f.setCity(m.getCity());
        f.setDenomination(m.getDenomination()); f.setIntention(m.getIntention()); f.setBio(m.getBio());
        f.setInterests(m.getInterests()); f.setDiscoverable(m.isDiscoverable()); return f;
    }
}
