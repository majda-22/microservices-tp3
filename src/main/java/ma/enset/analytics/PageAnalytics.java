package ma.enset.analytics;
import org.springframework.context.annotation.*;import java.util.function.Function;import java.time.Duration;import org.apache.kafka.streams.*;import org.apache.kafka.streams.kstream.*;import org.apache.kafka.streams.state.*;import org.apache.kafka.common.serialization.Serdes;import org.springframework.kafka.support.serializer.JsonSerde;
@Configuration public class PageAnalytics {
 @Bean Function<KStream<String,PageEvent>,KStream<String,Long>> analytics(){return PageAnalytics::aggregate;}
 public static KStream<String,Long> aggregate(KStream<String,PageEvent> events){return events.filter((k,e)->e!=null&&e.name()!=null&&e.duration()>100).selectKey((k,e)->e.name()).groupByKey(Grouped.with(Serdes.String(),new JsonSerde<>(PageEvent.class))).windowedBy(TimeWindows.ofSizeWithNoGrace(Duration.ofSeconds(5))).count(Materialized.<String,Long>as(Stores.inMemoryWindowStore("count-store",Duration.ofMinutes(2),Duration.ofSeconds(5),false)).withKeySerde(Serdes.String()).withValueSerde(Serdes.Long())).toStream().map((window,count)->KeyValue.pair(window.key()+"@"+window.window().start(),count));}
}
