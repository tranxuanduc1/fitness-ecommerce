package com.duc.commerce_core_service;

import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.boot.context.properties.ConfigurationPropertiesScan;
import org.springframework.scheduling.annotation.EnableScheduling;

@ConfigurationPropertiesScan
@SpringBootApplication
@EnableScheduling
public class CommerceCoreServiceApplication {

	public static void main(String[] args) {
		SpringApplication.run(CommerceCoreServiceApplication.class, args);
	}

}
