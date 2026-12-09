package com.course.booking;

import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.boot.context.properties.ConfigurationPropertiesScan;
import org.springframework.data.jpa.repository.config.EnableJpaAuditing;

import java.util.TimeZone;

@SpringBootApplication
// ЛР11 п.1: Spring Data auditing; AuditorAware (SecurityAuditorAware) знаходиться автоматично
@EnableJpaAuditing
@ConfigurationPropertiesScan
public class BookingLab12Application {

    public static void main(String[] args) {
        TimeZone.setDefault(TimeZone.getTimeZone("UTC"));
        SpringApplication.run(BookingLab12Application.class, args);
    }
}
