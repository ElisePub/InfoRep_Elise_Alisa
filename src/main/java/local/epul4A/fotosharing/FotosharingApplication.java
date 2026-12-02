package local.epul4a.fotosharing;

import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.boot.context.properties.ConfigurationPropertiesScan;

@SpringBootApplication
@ConfigurationPropertiesScan
public class FotosharingApplication {

    public static void main(String[] args) {
        SpringApplication.run(FotosharingApplication.class, args);
    }
}

