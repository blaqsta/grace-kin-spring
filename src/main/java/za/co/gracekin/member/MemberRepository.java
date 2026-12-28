package za.co.gracekin.member;
import jakarta.persistence.LockModeType;
import java.util.*;
import org.springframework.data.jpa.repository.*;
import org.springframework.data.repository.query.Param;

public interface MemberRepository extends JpaRepository<Member,Long> {
    Optional<Member> findByEmail(String email);
    @Query("select m.id from DatingMember m where m.email=:email")
    Optional<Long> findIdByEmail(@Param("email") String email);
    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("select m from DatingMember m where m.id = :id")
    Optional<Member> lockById(@Param("id") long id);
    @Query("""
        select m from DatingMember m where m.id <> :actor and m.discoverable = true
        and not exists (select s.id from Swipe s where s.actorId = :actor and s.targetId = m.id)
        order by m.id
        """)
    List<Member> discover(@Param("actor") long actor, org.springframework.data.domain.Pageable pageable);
    @Query("""
        select count(m) from DatingMember m where m.id <> :actor and m.discoverable = true
        and not exists (select s.id from Swipe s where s.actorId = :actor and s.targetId = m.id)
        """)
    long countDiscoverable(@Param("actor") long actor);
    @Query("select m from DatingMember m where m.id in (select s.targetId from Swipe s where s.actorId=:actor and s.direction=:direction) order by m.id")
    List<Member> liked(@Param("actor") long actor,@Param("direction") za.co.gracekin.discovery.Swipe.Direction direction);
    @Query("""
        select m from DatingMember m where exists
        (select x.id from DatingMatch x where (x.memberLowId = :actor and x.memberHighId = m.id)
        or (x.memberHighId = :actor and x.memberLowId = m.id))
        order by m.id
        """)
    List<Member> matched(@Param("actor") long actor);
}
