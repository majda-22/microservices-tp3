package ma.enset.analytics;
import org.springframework.web.bind.annotation.*;import org.springframework.http.*;import jakarta.validation.Valid;import org.springframework.cloud.stream.function.StreamBridge;import java.time.Instant;import java.util.Map;
@RestController @RequestMapping("/api/events") public class EventController {
 private final StreamBridge bridge;public EventController(StreamBridge b){bridge=b;}
 @PostMapping public ResponseEntity<?> publish(@Valid @RequestBody EventRequest r,@RequestParam(defaultValue="false") boolean analytics){PageEvent event=new PageEvent(r.name(),r.user(),Instant.now(),r.duration());boolean sent=bridge.send(analytics?"analytics-input-out-0":"manual-out-0",event);return sent?ResponseEntity.accepted().body(Map.of("accepted",true,"topic",analytics?"T3":"T2","event",event)):ResponseEntity.status(503).body(Map.of("accepted",false));}
}
