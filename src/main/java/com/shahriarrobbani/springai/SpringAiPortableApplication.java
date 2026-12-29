package com.shahriarrobbani.springai;

import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.boot.context.properties.ConfigurationPropertiesScan;

@SpringBootApplication
@ConfigurationPropertiesScan
public class SpringAiPortableApplication {

	public static void main(String[] args) {
		SpringApplication.run(SpringAiPortableApplication.class, args);
	}

}
