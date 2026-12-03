package com.nimuapp.calendar.sync;

import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.boot.context.properties.ConfigurationPropertiesScan;

@SpringBootApplication
@ConfigurationPropertiesScan
public class CalendarSyncApplication {

	public static void main(String[] args) {
		SpringApplication.run(CalendarSyncApplication.class, args);
	}

}
