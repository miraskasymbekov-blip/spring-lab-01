package kz.iitu.reactivedemo;

import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;

@SpringBootApplication
public class ReactiveDemoApplication {

    public static void main(String[] args) {
        System.out.println("[reactive-demo] available processors = " + Runtime.getRuntime().availableProcessors());
        SpringApplication.run(ReactiveDemoApplication.class, args);
    }
}
