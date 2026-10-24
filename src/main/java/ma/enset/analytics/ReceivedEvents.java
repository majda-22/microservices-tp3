package ma.enset.analytics;
import org.springframework.stereotype.Component;import java.util.*;import java.util.concurrent.ConcurrentLinkedDeque;import java.util.concurrent.atomic.AtomicLong;
@Component public class ReceivedEvents {
 private final ConcurrentLinkedDeque<PageEvent> recent=new ConcurrentLinkedDeque<>();private final AtomicLong count=new AtomicLong();
 public void accept(PageEvent e){recent.addFirst(e);count.incrementAndGet();while(recent.size()>100)recent.pollLast();}
 public Map<String,Object> snapshot(){return Map.of("received",count.get(),"recent",new ArrayList<>(recent));}
}
