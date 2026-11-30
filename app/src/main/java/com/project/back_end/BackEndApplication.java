package com.project.back_end;

import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;

// @SpringBootApplication already scans com.project.back_end and its sub-packages.
// An extra @ComponentScan here would also break test slices such as @WebMvcTest,
// because it overrides the filters they use to load only the web layer.
@SpringBootApplication
public class BackEndApplication {

    public static void main(String[] args) {
        SpringApplication.run(BackEndApplication.class, args);
    }

}
