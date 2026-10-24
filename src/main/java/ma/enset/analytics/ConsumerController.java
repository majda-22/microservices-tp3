package ma.enset.analytics;
import org.springframework.web.bind.annotation.*;import java.util.Map;
@RestController public class ConsumerController {private final ReceivedEvents events;public ConsumerController(ReceivedEvents e){events=e;}@GetMapping("/api/consumed") public Map<String,Object> consumed(){return events.snapshot();}}
