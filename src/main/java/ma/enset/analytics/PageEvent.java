package ma.enset.analytics;
import java.time.Instant;public record PageEvent(String name,String user,Instant date,int duration){}
