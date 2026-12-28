package za.co.gracekin.discovery;

import java.time.LocalDate;
import java.time.Period;
import java.util.Arrays;
import java.util.List;
import org.springframework.data.domain.PageRequest;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.transaction.annotation.Isolation;
import za.co.gracekin.member.*;
import static za.co.gracekin.discovery.Swipe.Direction;

@Service
public class DiscoveryService {
    public enum Outcome { LIKED,PASSED,MATCHED,ALREADY_DECIDED }
    // Only public profile data is ever placed in the web model, not credentials or birth dates.
    public record Profile(long id,String name,int age,String city,String denomination,String intention,
                          String bio,List<String> interests,String initial) {}
    public record SwipeResult(Outcome outcome,Profile profile){}
    public record View(Profile current,long remaining,List<Profile> likes,List<Profile> matches,
                       long passedCount,boolean discoverable){}
    private final MemberRepository members;
    private final MemberService memberService;
    private final SwipeRepository swipes;
    private final MatchRepository matches;

    public DiscoveryService(MemberRepository members,MemberService memberService,SwipeRepository swipes,MatchRepository matches) {
        this.members=members;this.memberService=memberService;this.swipes=swipes;this.matches=matches;
    }
    private static Profile publicProfile(Member m){
        String name=m.getDisplayName();
        String initial=name.substring(0,name.offsetByCodePoints(0,1)).toUpperCase(java.util.Locale.ROOT);
        return new Profile(m.getId(),name,Period.between(m.getBirthDate(),LocalDate.now()).getYears(),m.getCity(),
            m.getDenomination(),m.getIntention(),m.getBio(),Arrays.stream(m.getInterests().split(",")).map(String::strip)
            .filter(x->!x.isEmpty()).limit(12).toList(),initial);
    }
    @Transactional(readOnly=true)
    public View discover(String email){
        Member actor=memberService.require(email);
        long id=actor.getId();
        var next=actor.isDiscoverable()?members.discover(id,PageRequest.of(0,1)):List.<Member>of();
        return new View(next.isEmpty()?null:publicProfile(next.getFirst()),
            actor.isDiscoverable()?members.countDiscoverable(id):0,
            members.liked(id,Direction.LIKE).stream().map(DiscoveryService::publicProfile).toList(),
            members.matched(id).stream().map(DiscoveryService::publicProfile).toList(),
            swipes.countByActorIdAndDirection(id,Direction.PASS),actor.isDiscoverable());
    }
    @Transactional(isolation=Isolation.READ_COMMITTED)
    public SwipeResult swipe(String email,long targetId,Direction direction){
        long actorId=memberService.requireId(email);
        if(actorId==targetId) throw new IllegalArgumentException("You cannot swipe on yourself.");
        // Always acquire both member row locks in ID order; concurrent reciprocal likes serialize.
        // PostgreSQL READ COMMITTED lets the second transaction see the first committed like.
        long low=Math.min(actorId,targetId),high=Math.max(actorId,targetId);
        Member first=members.lockById(low).orElseThrow(()->new IllegalArgumentException("Profile unavailable."));
        Member second=members.lockById(high).orElseThrow(()->new IllegalArgumentException("Profile unavailable."));
        Member actor=actorId==low?first:second,target=actorId==low?second:first;
        if(!actor.isDiscoverable()||!target.isDiscoverable()) throw new IllegalArgumentException("Profile unavailable.");
        Profile profile=publicProfile(target);
        if(swipes.findByActorIdAndTargetId(actorId,targetId).isPresent())
            return new SwipeResult(Outcome.ALREADY_DECIDED,profile);
        swipes.saveAndFlush(new Swipe(actorId,targetId,direction));
        if(direction==Direction.PASS) return new SwipeResult(Outcome.PASSED,profile);
        if(swipes.existsByActorIdAndTargetIdAndDirection(targetId,actorId,Direction.LIKE)){
            if(!matches.existsByMemberLowIdAndMemberHighId(low,high))
                matches.saveAndFlush(new DatingMatch(low,high));
            return new SwipeResult(Outcome.MATCHED,profile);
        }
        return new SwipeResult(Outcome.LIKED,profile);
    }
    @Transactional
    public void resetPassed(String email){
        long id=memberService.requireId(email);
        members.lockById(id).orElseThrow();
        swipes.deleteByActorIdAndDirection(id,Direction.PASS);
    }
}
