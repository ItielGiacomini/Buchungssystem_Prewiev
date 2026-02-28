package com.projekt.buchungssystem;

import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.scheduling.annotation.EnableAsync;

@SpringBootApplication
@EnableAsync
public class BuchungssystemApplication {

	public static void main(String[] args) {
		SpringApplication.run(BuchungssystemApplication.class, args);
	}

}
