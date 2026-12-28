package za.co.gracekin.discovery;
import jakarta.persistence.*;
import java.time.Instant;

@Entity
@Table(name="matches",uniqueConstraints=@UniqueConstraint(columnNames={"member_low_id","member_high_id"}))
public class DatingMatch {
    @Id @GeneratedValue(strategy=GenerationType.IDENTITY) private Long id;
    @Column(name="member_low_id",nullable=false) private Long memberLowId;
    @Column(name="member_high_id",nullable=false) private Long memberHighId;
    @Column(name="created_at",nullable=false,updatable=false) private Instant createdAt=Instant.now();
    protected DatingMatch(){}
    public DatingMatch(long a,long b){
        if(a==b) throw new IllegalArgumentException("Cannot match yourself");
        memberLowId=Math.min(a,b);memberHighId=Math.max(a,b);
    }
}
