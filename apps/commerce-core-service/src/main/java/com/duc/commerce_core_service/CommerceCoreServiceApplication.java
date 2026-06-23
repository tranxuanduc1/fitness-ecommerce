package com.duc.commerce_core_service;

import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.boot.context.properties.ConfigurationPropertiesScan;

@ConfigurationPropertiesScan
@SpringBootApplication
public class CommerceCoreServiceApplication {

	public static void main(String[] args) {
		SpringApplication.run(CommerceCoreServiceApplication.class, args);
	}

}
