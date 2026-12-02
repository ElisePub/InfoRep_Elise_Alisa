package local.epul4A.fotosharing;

import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;

@SpringBootApplication
@ConfigurationPropertiesScan
public class FotosharingApplication {

    public static void main(String[] args) {
        SpringApplication.run(UploaddemoApplication.class, args);
    }
}

