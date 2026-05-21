package com.autobrand.autobrand;

import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.scheduling.annotation.EnableScheduling;

@SpringBootApplication
@EnableScheduling
public class AutobrandApplication {

	public static void main(String[] args) {
		SpringApplication.run(AutobrandApplication.class, args);
	}

}
