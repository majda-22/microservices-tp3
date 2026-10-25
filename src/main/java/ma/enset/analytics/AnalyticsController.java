package ma.enset.analytics;
import org.springframework.web.bind.annotation.*;import org.springframework.http.MediaType;import org.springframework.cloud.stream.binder.kafka.streams.InteractiveQueryService;import org.apache.kafka.streams.*;import org.apache.kafka.streams.kstream.Windowed;import org.apache.kafka.streams.state.*;import java.time.*;import java.util.*;import reactor.core.publisher.Flux;
@RestController public class AnalyticsController {
 public record WindowCount(String page,long windowStart,long count){}
 public record Snapshot(Instant timestamp,int windowSeconds,boolean ready,List<WindowCount> rows){}
 private final InteractiveQueryService queries;public AnalyticsController(InteractiveQueryService q){queries=q;}
 @GetMapping("/api/analytics") public Snapshot counts(){Instant now=Instant.now();List<WindowCount> rows=new ArrayList<>();try{ReadOnlyWindowStore<String,Long> store=queries.getQueryableStore("count-store",QueryableStoreTypes.windowStore());try(KeyValueIterator<Windowed<String>,Long> values=store.fetchAll(now.minusSeconds(30),now)){while(values.hasNext()){var v=values.next();rows.add(new WindowCount(v.key.key(),v.key.window().start(),v.value));}}rows.sort(Comparator.comparingLong(WindowCount::windowStart).thenComparing(WindowCount::page));return new Snapshot(now,5,true,rows);}catch(org.apache.kafka.streams.errors.InvalidStateStoreException|IllegalStateException e){return new Snapshot(now,5,false,List.of());}}
 @GetMapping(value="/analytics",produces=MediaType.TEXT_EVENT_STREAM_VALUE) public Flux<Snapshot> stream(){return Flux.interval(Duration.ZERO,Duration.ofSeconds(1)).map(tick->counts()).onBackpressureLatest();}
}
