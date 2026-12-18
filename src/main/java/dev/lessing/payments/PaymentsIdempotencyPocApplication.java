package dev.lessing.payments;

import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;

@SpringBootApplication
public class PaymentsIdempotencyPocApplication {

	public static void main(String[] args) {
		SpringApplication.run(PaymentsIdempotencyPocApplication.class, args);
	}

}
