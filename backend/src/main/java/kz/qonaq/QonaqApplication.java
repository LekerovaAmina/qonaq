package kz.qonaq;

import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.scheduling.annotation.EnableScheduling;

@SpringBootApplication
@EnableScheduling
@org.springframework.scheduling.annotation.EnableAsync
public class QonaqApplication {
    public static void main(String[] args) {
        SpringApplication.run(QonaqApplication.class, args);
    }
}
