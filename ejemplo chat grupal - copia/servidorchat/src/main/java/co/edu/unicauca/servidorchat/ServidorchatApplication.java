package co.edu.unicauca.servidorchat;

import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.scheduling.annotation.EnableScheduling;

@SpringBootApplication
@EnableScheduling
public class ServidorchatApplication {

	public static void main(String[] args) {
		SpringApplication.run(ServidorchatApplication.class, args);
	}

}
