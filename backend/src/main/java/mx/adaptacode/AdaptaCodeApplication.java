package mx.adaptacode;

import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.boot.context.properties.ConfigurationPropertiesScan;

@SpringBootApplication
@ConfigurationPropertiesScan
public class AdaptaCodeApplication {

    public static void main(String[] args) {
        SpringApplication.run(AdaptaCodeApplication.class, args);
    }
}
