package ma.enset.analytics;
import org.springframework.context.annotation.*;import java.util.function.Supplier;import java.time.Instant;import java.util.concurrent.ThreadLocalRandom;
@Configuration public class Suppliers {@Bean Supplier<PageEvent> pageEvents(){return ()->{var r=ThreadLocalRandom.current();return new PageEvent(r.nextBoolean()?"P1":"P2",r.nextBoolean()?"U1":"U2",Instant.now(),r.nextInt(50,1000));};}}
