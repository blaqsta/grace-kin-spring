package za.co.gracekin.discovery;
import java.util.Optional;
import org.springframework.data.jpa.repository.JpaRepository;
public interface SwipeRepository extends JpaRepository<Swipe,Long> {
    Optional<Swipe> findByActorIdAndTargetId(Long actorId,Long targetId);
    boolean existsByActorIdAndTargetIdAndDirection(Long actorId,Long targetId,Swipe.Direction direction);
    long countByActorIdAndDirection(Long actorId,Swipe.Direction direction);
    long deleteByActorIdAndDirection(Long actorId,Swipe.Direction direction);
}
