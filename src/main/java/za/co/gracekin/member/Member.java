package za.co.gracekin.member;

import jakarta.persistence.*;
import java.time.*;

@Entity(name="DatingMember")
@Table(name="members")
public class Member {
    @Id @GeneratedValue(strategy=GenerationType.IDENTITY) private Long id;
    @Column(nullable=false, unique=true, length=254) private String email;
    @Column(name="password_hash",nullable=false,length=100) private String passwordHash;
    @Column(name="display_name",nullable=false,length=60) private String displayName;
    @Column(name="birth_date",nullable=false) private LocalDate birthDate;
    @Column(nullable=false,length=80) private String city;
    @Column(nullable=false,length=80) private String denomination="";
    @Column(nullable=false,length=40) private String intention;
    @Column(nullable=false,length=1000) private String bio="";
    @Column(nullable=false,length=250) private String interests="";
    @Column(nullable=false) private boolean discoverable;
    @Column(name="created_at",nullable=false,updatable=false) private Instant createdAt=Instant.now();

    protected Member() {}
    public Member(String email,String passwordHash,LocalDate birthDate,ProfileForm form) {
        this.email=email; this.passwordHash=passwordHash; this.birthDate=birthDate; updateProfile(form);
    }
    public void updateProfile(ProfileForm form) {
        displayName=form.getDisplayName().strip(); city=form.getCity().strip();
        denomination=form.getDenomination().strip(); intention=form.getIntention();
        bio=form.getBio().strip(); interests=form.getInterests().strip(); discoverable=form.isDiscoverable();
    }
    public Long getId(){return id;} public String getEmail(){return email;}
    public String getPasswordHash(){return passwordHash;} public String getDisplayName(){return displayName;}
    public LocalDate getBirthDate(){return birthDate;} public String getCity(){return city;}
    public String getDenomination(){return denomination;} public String getIntention(){return intention;}
    public String getBio(){return bio;} public String getInterests(){return interests;}
    public boolean isDiscoverable(){return discoverable;}
}
