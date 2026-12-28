package za.co.gracekin.discovery;
import org.springframework.data.jpa.repository.JpaRepository;
public interface MatchRepository extends JpaRepository<DatingMatch,Long> {
    boolean existsByMemberLowIdAndMemberHighId(Long low,Long high);
}
