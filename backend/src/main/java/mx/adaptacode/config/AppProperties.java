package mx.adaptacode.config;

import org.springframework.boot.context.properties.ConfigurationProperties;

import java.util.List;

@ConfigurationProperties(prefix = "adaptacode")
public record AppProperties(
        boolean seedDemo,
        Cors cors,
        Jwt jwt,
        Tutor tutor
) {
    public record Cors(List<String> allowedOrigins) {}
    public record Jwt(String secret, long expirationSeconds) {}
    public record Tutor(Llm llm) {
        public record Llm(boolean enabled, String apiUrl, String apiKey, String model) {}
    }
}
