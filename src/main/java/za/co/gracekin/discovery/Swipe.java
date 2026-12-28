package za.co.gracekin.discovery;
import jakarta.persistence.*;
import java.time.Instant;

@Entity
@Table(name="swipes",uniqueConstraints=@UniqueConstraint(columnNames={"actor_id","target_id"}))
public class Swipe {
    public enum Direction { LIKE,PASS }
    @Id @GeneratedValue(strategy=GenerationType.IDENTITY) private Long id;
    @Column(name="actor_id",nullable=false) private Long actorId;
    @Column(name="target_id",nullable=false) private Long targetId;
    @Enumerated(EnumType.STRING) @Column(nullable=false,length=8) private Direction direction;
    @Column(name="created_at",nullable=false,updatable=false) private Instant createdAt=Instant.now();
    protected Swipe(){}
    public Swipe(long actor,long target,Direction direction){this.actorId=actor;this.targetId=target;this.direction=direction;}
    public Direction getDirection(){return direction;}
}
