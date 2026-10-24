package ma.enset.analytics;
import org.springframework.context.annotation.*;import java.util.function.Consumer;
@Configuration public class Consumers {@Bean Consumer<PageEvent> receive(ReceivedEvents events){return events::accept;}}
