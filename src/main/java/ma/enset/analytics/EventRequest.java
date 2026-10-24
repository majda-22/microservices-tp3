package ma.enset.analytics;
import jakarta.validation.constraints.*;
public record EventRequest(@NotBlank @Size(max=80) String name,@NotBlank @Size(max=80) String user,@Min(0) @Max(600000) int duration){}
